package com.ebicep.warlords.leaderboards;

import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Category;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.GameType;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Meta;
import com.ebicep.warlords.leaderboards.GameLeaderboardModel.Window;

import javax.annotation.Nullable;
import java.util.List;

/**
 * What one player has chosen on the switchers. Held as ids, not indexes, so it still means the same board after a
 * sync changes the definitions; an id that no longer exists falls back to the first choice.
 */
public final class GameLeaderboardSelection {

    public static final String DEFAULT_GAME_TYPE = "pve";

    private String gameTypeId = DEFAULT_GAME_TYPE;
    private String categoryId = null;
    private String windowKey = null;
    private int page = 0;

    /**
     * The selection matched against a sync's definitions.
     */
    public record Resolved(GameType gameType, Category category, Window window) {
    }

    @Nullable
    public Resolved resolve(Meta meta) {
        GameType gameType = gameType(meta);
        Category category = gameType == null ? null : category(gameType);
        Window window = window(meta);
        if (gameType == null || category == null || window == null) {
            return null;
        }
        return new Resolved(gameType, category, window);
    }

    @Nullable
    public GameType gameType(Meta meta) {
        return find(meta.gameTypes(), gameTypeId, GameType::id);
    }

    @Nullable
    public Category category(GameType gameType) {
        return find(gameType.categories(), categoryId, Category::id);
    }

    @Nullable
    public Window window(Meta meta) {
        return find(meta.windows(), windowKey, Window::key);
    }

    private static <T> T find(List<T> values, @Nullable String id, java.util.function.Function<T, String> getId) {
        if (values.isEmpty()) {
            return null;
        }
        for (T value : values) {
            if (getId.apply(value).equals(id)) {
                return value;
            }
        }
        return values.get(0);
    }

    public void setGameType(GameType gameType) {
        this.gameTypeId = gameType.id();
        this.categoryId = null;
    }

    public void setCategory(Category category) {
        this.categoryId = category.id();
    }

    public void setWindow(Window window) {
        this.windowKey = window.key();
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }
}
