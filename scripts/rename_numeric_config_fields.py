#!/usr/bin/env python3
"""
Rename config numeric field keys for unit/clarity (Ticks, Seconds, Percent).
Entity-scoped JSON updates + Java config key literals.
"""
from __future__ import annotations

import json
import re
import sys
from collections import defaultdict
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
JAVA_ROOT = REPO / "src" / "main" / "java"
CONFIG_DIR = REPO / "config"

ENTITY_FIELD_OVERRIDES: dict[tuple[str, str], str] = {
    ("dimensionalWarp", "ticks"): "timeWarpDurationReductionTicks",
}

# Float fields that are stored as whole-number percents in config.
FLOAT_PERCENT_FIELD_NAMES = frozenset(
    {
        "damageIncrease",
        "speedIncrease",
        "damageReduction",
        "incomingDamageReduction",
        "meleeDamageReduction",
        "damageReductionDecrease",
        "waterBreathKnockbackIncrease",
        "fireballCritChanceIncrease",
        "mercifulHexDamageIncrease",
        "infusionSpeedIncrease",
        "vindicateDamageReduction",
    }
)


def parse_spec_boost_entities() -> dict[str, list[tuple[str, str]]]:
    boost_dir = JAVA_ROOT / "com/ebicep/warlords/player/general/specboosts/boosts"
    entities: dict[str, list[tuple[str, str]]] = defaultdict(list)
    field_re = re.compile(r'getValue\("([^"]+)",\s*(int|float)\.class\)')
    entity_re = re.compile(r'getConfigFieldName\(\)\s*\{\s*return\s+"([^"]+)";')
    for path in boost_dir.glob("*.java"):
        text = path.read_text(encoding="utf-8")
        m = entity_re.search(text)
        if not m:
            continue
        entity = m.group(1)
        for field, typ in field_re.findall(text):
            entities[entity].append((field, typ))
    return entities


def parse_ability_entities() -> dict[str, list[tuple[str, str]]]:
    entities: dict[str, list[tuple[str, str]]] = defaultdict(list)
    field_re = re.compile(
        r'getAbilityConfigValue\([^,]+,\s*builder\.getAppendedFieldName\("([^"]+)"\),\s*(int|float)\.class\)'
    )
    for path in (JAVA_ROOT / "com/ebicep/warlords/abilities").rglob("*.java"):
        text = path.read_text(encoding="utf-8")
        create = re.search(r'AbstractAbilityBuilder\.create\("([^"]+)"\)', text)
        if not create:
            continue
        entity = create.group(1)
        for field, typ in field_re.findall(text):
            entities[entity].append((field, typ))
    return entities


def propose_rename(entity: str, field: str, java_type: str) -> str | None:
    override = ENTITY_FIELD_OVERRIDES.get((entity, field))
    if override:
        return override

    if field.endswith(("Percent", "Percentage", "Ticks", "Seconds", "Blocks")):
        return None
    if field in ("tickDuration",) or field.endswith("TickDuration"):
        return None

    if java_type == "int":
        if field.endswith("Interval"):
            return None
        if field.endswith(("Duration", "Period")):
            if "Tick" in field and field.endswith("Period"):
                return None
            return field + "Ticks"
        return None

    # float durations stored as seconds
    if field.endswith(("Duration", "Period")):
        return field + "Seconds"

    if "Percent" in field or "Multiplier" in field:
        return None

    if field in FLOAT_PERCENT_FIELD_NAMES:
        return field + "Percent"

    return None


def build_rename_map(entities: dict[str, list[tuple[str, str]]]) -> dict[str, dict[str, str]]:
    out: dict[str, dict[str, str]] = {}
    for entity, fields in entities.items():
        mapping: dict[str, str] = {}
        for field, typ in fields:
            new_name = propose_rename(entity, field, typ)
            if new_name and new_name != field:
                mapping[field] = new_name
        if mapping:
            out[entity] = mapping
    return out


def rename_entity_object(obj: dict, mapping: dict[str, str]) -> None:
    for old, new in list(mapping.items()):
        if old in obj:
            obj[new] = obj.pop(old)


def walk_config_data(data: dict, rename_maps: dict[str, dict[str, str]]) -> None:
    inner = data.get("data")
    if not isinstance(inner, dict):
        return
    for namespace_obj in inner.values():
        if not isinstance(namespace_obj, dict):
            continue
        for entity_key, entity_obj in namespace_obj.items():
            if not isinstance(entity_obj, dict):
                continue
            mapping = rename_maps.get(entity_key)
            if mapping:
                rename_entity_object(entity_obj, mapping)


def apply_java_renames(rename_maps: dict[str, dict[str, str]]) -> int:
    updated = 0

    boost_dir = JAVA_ROOT / "com/ebicep/warlords/player/general/specboosts/boosts"
    for path in boost_dir.glob("*.java"):
        text = path.read_text(encoding="utf-8")
        m = re.search(r'getConfigFieldName\(\)\s*\{\s*return\s+"([^"]+)";', text)
        if not m:
            continue
        mapping = rename_maps.get(m.group(1))
        if not mapping:
            continue
        original = text
        for old, new in mapping.items():
            text = text.replace(f'getValue("{old}",', f'getValue("{new}",')
        if text != original:
            path.write_text(text, encoding="utf-8")
            updated += 1

    for path in (JAVA_ROOT / "com/ebicep/warlords/abilities").rglob("*.java"):
        text = path.read_text(encoding="utf-8")
        create = re.search(r'AbstractAbilityBuilder\.create\("([^"]+)"\)', text)
        if not create:
            continue
        mapping = rename_maps.get(create.group(1))
        if not mapping:
            continue
        original = text
        for old, new in mapping.items():
            text = text.replace(f'getAppendedFieldName("{old}")', f'getAppendedFieldName("{new}")')
        if text != original:
            path.write_text(text, encoding="utf-8")
            updated += 1

    return updated


def main() -> int:
    dry_run = "--dry-run" in sys.argv
    entities: dict[str, list[tuple[str, str]]] = defaultdict(list)
    for source in (parse_spec_boost_entities(), parse_ability_entities()):
        for k, v in source.items():
            entities[k].extend(v)

    rename_maps = build_rename_map(entities)
    print(f"Entities with renames: {len(rename_maps)}", file=sys.stderr)
    for entity, mapping in sorted(rename_maps.items()):
        for old, new in sorted(mapping.items()):
            print(f"  {entity}: {old} -> {new}")

    if dry_run:
        return 0

    for config_path in sorted(CONFIG_DIR.glob("*.json")):
        doc = json.loads(config_path.read_text(encoding="utf-8"))
        walk_config_data(doc, rename_maps)
        config_path.write_text(
            json.dumps(doc, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
        )
        print(f"Updated {config_path.name}")

    n = apply_java_renames(rename_maps)
    print(f"Updated {n} Java files")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())