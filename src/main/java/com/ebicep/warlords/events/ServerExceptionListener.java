package com.ebicep.warlords.events;

import com.destroystokyo.paper.event.server.ServerExceptionEvent;
import com.destroystokyo.paper.exception.ServerException;
import com.destroystokyo.paper.exception.ServerPluginException;
import com.ebicep.warlords.Warlords;
import com.ebicep.warlords.util.chat.ChatUtils;
import com.ebicep.warlords.util.java.JavaUtils;
import org.bukkit.event.EventException;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Forwards uncaught exceptions from this plugin to the Discord errors channel.
 * <p>
 * Paper already logs them to console. This can be called off the main thread.
 */
public class ServerExceptionListener implements Listener {

    @EventHandler
    public void onServerException(ServerExceptionEvent event) {
        try {
            ServerException exception = event.getException();
            if (exception instanceof ServerPluginException pluginException && pluginException.getResponsiblePlugin() != Warlords.getInstance()) {
                return;
            }
            Throwable cause = exception.getCause() != null ? exception.getCause() : exception;
            while (cause instanceof EventException && cause.getCause() != null) {
                cause = cause.getCause();
            }
            ChatUtils.MessageType.sendErrorToAdmin(JavaUtils.throwableToString(cause, 10));
        } catch (Throwable t) {
            // never rethrow, that would be reported as another server exception
            Warlords.getInstance().getComponentLogger().error("Failed to report server exception", t);
        }
    }

}
