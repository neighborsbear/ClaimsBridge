package io.github.neighborsbear.claimsbridge.client;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jetbrains.annotations.Nullable;

/** The last party invitation. Open Parties and Claims tells the invited player only through a clickable chat message. */
record PartyInvite(String from, String command) {
    private static final String JOIN = "/oparties join ";
    @Nullable private static PartyInvite last;

    @Nullable
    static PartyInvite last() {
        return last;
    }

    static void clear() {
        last = null;
    }

    static void read(Component message) {
        String command = joinCommand(message);
        if (command != null) last = new PartyInvite(inviter(message), command.substring(1));
    }

    @Nullable
    private static String joinCommand(Component part) {
        ClickEvent click = part.getStyle().getClickEvent();
        if (click != null && click.getAction() == ClickEvent.Action.RUN_COMMAND && click.getValue().startsWith(JOIN)) return click.getValue();
        for (Component child : part.getSiblings()) {
            String command = joinCommand(child);
            if (command != null) return command;
        }
        return null;
    }

    private static String inviter(Component part) {
        if (part.getContents() instanceof TranslatableContents text && text.getKey().equals("gui.xaero_parties_invite_target_message") && text.getArgs().length > 0) {
            return text.getArgs()[0] instanceof Component name ? name.getString() : String.valueOf(text.getArgs()[0]);
        }
        for (Component child : part.getSiblings()) {
            String name = inviter(child);
            if (!name.isEmpty()) return name;
        }
        return "";
    }
}
