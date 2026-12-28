package io.github.neighborsbear.claimsbridge.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;
import xaero.pac.client.api.OpenPACClientAPI;
import xaero.pac.client.claims.api.IClientClaimsManagerAPI;
import xaero.pac.client.parties.party.api.IClientPartyAPI;
import xaero.pac.client.parties.party.api.IClientPartyStorageAPI;
import xaero.pac.common.claims.player.api.IPlayerChunkClaimAPI;
import xaero.pac.common.claims.result.api.AreaClaimResult;
import xaero.pac.common.claims.result.api.ClaimResult;
import xaero.pac.common.parties.party.member.PartyMemberRank;
import xaero.pac.common.parties.party.member.api.IPartyMemberAPI;

/** Claiming the chunks around the player and managing the party, all with the mouse. */
public final class LandScreen extends Screen {
    private static final int PANEL = 150;
    private static final int GAP = 10;
    private static final int ROW = 18;
    private static final int REFRESH_TICKS = 40;
    private static final int MESSAGE_TICKS = 120;

    /** What the server said about the last claim, shown under the map. */
    private static List<Component> message = List.of();
    private static int messageTicks;

    private record Row(@Nullable UUID player, Component text, @Nullable Button button) {}

    @Nullable private final Screen parent;
    @Nullable private Terrain terrain;
    private ChunkPos center = ChunkPos.ZERO;
    private int reach;
    private int cell;
    private int left;
    private int top;
    private int ticks;
    /** Corners of the area being dragged, in chunks, and the mouse button that drags it. */
    @Nullable private int[] area;
    private int areaButton;

    private final List<Row> rows = new ArrayList<>();
    private String shown = "";
    private int scroll;
    /** The party ends for everyone, so its button asks once more. */
    private boolean confirmEnd;

    public LandScreen(@Nullable Screen parent) {
        super(Component.translatable("claims_bridge.land.title"));
        this.parent = parent;
    }

    static void onClaimResult(AreaClaimResult result) {
        List<Component> lines = new ArrayList<>(result.getCustomReasons());
        boolean explained = !lines.isEmpty();
        for (ClaimResult.Type type : result.getResultTypesIterable()) {
            if (type.message == null || explained && (type == ClaimResult.Type.ADDON_FORBIDS || type == ClaimResult.Type.ADDON_INTERRUPTS)) continue;
            Component line = type == ClaimResult.Type.TOO_FAR ? Component.translatable("claims_bridge.land.too_far") : type.message;
            lines.add(line.copy().withStyle(type.success ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        message = lines;
        messageTicks = MESSAGE_TICKS;
    }

    private static IClientClaimsManagerAPI claims() {
        return OpenPACClientAPI.get().getClaimsManager();
    }

    private static IClientPartyStorageAPI parties() {
        return OpenPACClientAPI.get().getClientPartyStorage();
    }

    private ResourceLocation dimension() {
        return minecraft.level.dimension().location();
    }

    @Override
    protected void init() {
        // As far as the server lets a player claim, if that fits on the screen
        reach = Mth.clamp(claims().getMaxClaimDistance(), 3, 7);
        cell = Mth.clamp(Math.min(height - 54, width - PANEL - GAP - 20) / chunks(), 6, 32);
        // Where there is room, every block gets the same whole number of pixels on the screen
        int even = 16 / Mth.clamp(Integer.lowestOneBit((int) minecraft.getWindow().getGuiScale()), 1, 16);
        if (cell >= Math.max(even, 8)) cell -= cell % even;
        left = (width - mapSize() - GAP - PANEL) / 2;
        top = (height - mapSize() - 38) / 2 + 12;
        if (terrain == null) terrain = new Terrain(chunks());
        refreshTerrain();
        buildPanel();
    }

    private int chunks() {
        return reach * 2 + 1;
    }

    private int mapSize() {
        return chunks() * cell;
    }

    private int panelX() {
        return left + mapSize() + GAP;
    }

    private void refreshTerrain() {
        center = minecraft.player.chunkPosition();
        terrain.update(minecraft.level, new ChunkPos(center.x - reach, center.z - reach), minecraft.player.getBlockY());
    }

    @Override
    public void tick() {
        if (messageTicks > 0 && --messageTicks == 0) message = List.of();
        if (++ticks % REFRESH_TICKS == 0 || !center.equals(minecraft.player.chunkPosition())) refreshTerrain();
        if (!shown.equals(state())) buildPanel();
    }

    /** Changes whenever the panel has something else to show. */
    private String state() {
        StringBuilder state = new StringBuilder();
        IClientPartyAPI party = parties().getParty();
        if (party != null) {
            state.append(party.getId());
            party.getMemberInfoStream().forEach(m -> state.append(m.getUUID()).append(m.getRank()).append(m.isOwner()));
            party.getInvitedPlayersStream().forEach(p -> state.append('?').append(p.getUUID()));
        }
        for (PlayerInfo player : minecraft.getConnection().getOnlinePlayers()) state.append('+').append(player.getProfile().getId());
        return state.append(parties().isLoading()).append(PartyInvite.last()).append(confirmEnd).toString();
    }

    private void buildPanel() {
        shown = state();
        clearWidgets();
        rows.clear();
        IClientPartyAPI party = parties().getParty();
        int bottom = bottom() - ROW;
        addRenderableWidget(Button.builder(Component.translatable("claims_bridge.land.settings"), b ->
            OpenPACClientAPI.get().getPlayerConfigClientStorageManager().openMyPlayerConfigScreen(this, this)).bounds(panelX(), bottom, 74, ROW)
            .tooltip(Tooltip.create(Component.translatable("claims_bridge.land.settings.about"))).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(panelX() + 76, bottom, 74, ROW).build());

        UUID me = minecraft.player.getUUID();
        if (party == null) {
            PartyInvite invite = PartyInvite.last();
            if (invite != null) {
                rows.add(new Row(null, Component.translatable("claims_bridge.party.invited_by", invite.from()), small("claims_bridge.party.accept", () -> {
                    command(invite.command());
                    PartyInvite.clear();
                })));
            }
            wide(Component.translatable("claims_bridge.party.create"), () -> command("oparties create"));
        } else {
            PartyInvite.clear();
            IPartyMemberAPI mine = party.getMemberInfo(me);
            boolean staff = mine != null && (mine.isOwner() || mine.getRank().ordinal() >= PartyMemberRank.MODERATOR.ordinal());
            party.getMemberInfoStream().sorted(Comparator.comparing((IPartyMemberAPI m) -> !m.isOwner()).thenComparing(IPartyMemberAPI::getUsername)).forEach(member -> {
                boolean canKick = staff && !member.isOwner() && !member.getUUID().equals(me) && (mine.isOwner() || member.getRank().ordinal() < mine.getRank().ordinal());
                Component name = Component.literal(member.getUsername()).withStyle(member.isOwner() ? ChatFormatting.GOLD : online(member.getUUID()) == null ? ChatFormatting.GRAY : ChatFormatting.WHITE);
                rows.add(new Row(member.getUUID(), name, canKick ? small("claims_bridge.party.kick", () -> command("oparties member kick " + member.getUsername())) : null));
            });
            if (staff) {
                minecraft.getConnection().getOnlinePlayers().stream().filter(p -> party.getMemberInfo(p.getProfile().getId()) == null)
                    .sorted(Comparator.comparing(p -> p.getProfile().getName())).forEach(player -> {
                        String name = player.getProfile().getName();
                        boolean invited = party.isInvited(player.getProfile().getId());
                        Button invite = small(invited ? "claims_bridge.party.waiting" : "claims_bridge.party.invite", () -> command("oparties member invite " + name));
                        invite.active = !invited;
                        invite.setTooltip(Tooltip.create(Component.translatable("claims_bridge.party.invite.about")));
                        rows.add(new Row(player.getProfile().getId(), Component.literal(name).withStyle(ChatFormatting.AQUA), invite));
                    });
            }
            if (mine != null && mine.isOwner()) {
                wide(Component.translatable(confirmEnd ? "claims_bridge.party.end.sure" : "claims_bridge.party.end").withStyle(confirmEnd ? ChatFormatting.RED : ChatFormatting.WHITE), () -> {
                    if (confirmEnd) command("oparties destroy confirm");
                    confirmEnd = !confirmEnd;
                });
            } else {
                wide(Component.translatable("claims_bridge.party.leave"), () -> command("oparties leave"));
            }
        }
        for (Row row : rows) if (row.button != null) addRenderableWidget(row.button);
        placeRows();
    }

    private void wide(Component text, Runnable action) {
        addRenderableWidget(Button.builder(text, b -> action.run()).bounds(panelX(), bottom() - ROW * 2 - 2, PANEL, ROW).build());
    }

    private Button small(String key, Runnable action) {
        return Button.builder(Component.translatable(key), b -> action.run()).size(50, 14).build();
    }

    private void command(String command) {
        minecraft.getConnection().sendCommand(command);
    }

    @Nullable
    private PlayerInfo online(UUID player) {
        return minecraft.getConnection().getPlayerInfo(player);
    }

    private int bottom() {
        return top + mapSize() + 1;
    }

    private int listTop() {
        return top + 14;
    }

    private int visibleRows() {
        return Math.max(1, (bottom() - ROW * 2 - 4 - listTop()) / ROW);
    }

    private void placeRows() {
        scroll = Mth.clamp(scroll, 0, Math.max(0, rows.size() - visibleRows()));
        for (int i = 0; i < rows.size(); i++) {
            Button button = rows.get(i).button;
            if (button == null) continue;
            int line = i - scroll;
            button.visible = line >= 0 && line < visibleRows();
            button.setPosition(panelX() + PANEL - 52, listTop() + line * ROW + 2);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        IClientClaimsManagerAPI claims = claims();
        graphics.drawString(font, Component.translatable("claims_bridge.land.count", claims.getClaimCount(), claims.getClaimLimit()), left, top - 12, 0xFFFFFFFF);
        graphics.renderOutline(left - 1, top - 1, mapSize() + 2, mapSize() + 2, 0xFF000000);
        terrain.draw(graphics, left, top, mapSize());
        renderClaims(graphics);
        renderPlayer(graphics);
        int[] over = chunkAt(mouseX, mouseY);
        if (area != null) {
            int color = areaButton == 0 ? 0xFFFFE080 : 0xFFFF6060;
            outline(graphics, Math.min(area[0], area[2]), Math.min(area[1], area[3]), Math.max(area[0], area[2]), Math.max(area[1], area[3]), color & 0x60FFFFFF, color);
        } else if (over != null) {
            outline(graphics, over[0], over[1], over[0], over[1], 0x30FFFFFF, 0xFFFFFFFF);
        }
        renderLines(graphics);
        renderPanel(graphics);
        if (over != null && area == null) {
            IPlayerChunkClaimAPI claim = claims.get(dimension(), over[0], over[1]);
            graphics.renderTooltip(font, claim == null ? Component.translatable("claims_bridge.land.free") : claims.getFullName(claim), mouseX, mouseY);
        }
    }

    private void renderClaims(GuiGraphics graphics) {
        for (int x = 0; x < chunks(); x++) {
            for (int z = 0; z < chunks(); z++) {
                int cx = center.x - reach + x;
                int cz = center.z - reach + z;
                int x0 = left + x * cell;
                int y0 = top + z * cell;
                IPlayerChunkClaimAPI claim = claims().get(dimension(), cx, cz);
                if (claim == null) {
                    graphics.fill(x0, y0, x0 + 1, y0 + cell, 0x28000000);
                    graphics.fill(x0, y0, x0 + cell, y0 + 1, 0x28000000);
                    continue;
                }
                int color = claims().getColor(claim, dimension()) & 0xFFFFFF;
                graphics.fill(x0, y0, x0 + cell, y0 + cell, 0x60000000 | color);
                int line = 0xFF000000 | color;
                if (differs(claim, cx - 1, cz)) graphics.fill(x0, y0, x0 + 1, y0 + cell, line);
                if (differs(claim, cx + 1, cz)) graphics.fill(x0 + cell - 1, y0, x0 + cell, y0 + cell, line);
                if (differs(claim, cx, cz - 1)) graphics.fill(x0, y0, x0 + cell, y0 + 1, line);
                if (differs(claim, cx, cz + 1)) graphics.fill(x0, y0 + cell - 1, x0 + cell, y0 + cell, line);
            }
        }
    }

    private boolean differs(IPlayerChunkClaimAPI claim, int cx, int cz) {
        IPlayerChunkClaimAPI other = claims().get(dimension(), cx, cz);
        return other == null || !other.isSameClaimType(claim);
    }

    private void renderPlayer(GuiGraphics graphics) {
        double x = left + (minecraft.player.getX() / 16 - center.x + reach) * cell;
        double y = top + (minecraft.player.getZ() / 16 - center.z + reach) * cell;
        PlayerFaceRenderer.draw(graphics, minecraft.player.getSkin(), Mth.floor(x) - 4, Mth.floor(y) - 4, 8);
        graphics.renderOutline(Mth.floor(x) - 5, Mth.floor(y) - 5, 10, 10, 0xFFFFFFFF);
    }

    private void outline(GuiGraphics graphics, int x0, int z0, int x1, int z1, int fill, int line) {
        int x = left + (x0 - center.x + reach) * cell;
        int y = top + (z0 - center.z + reach) * cell;
        int w = (x1 - x0 + 1) * cell;
        int h = (z1 - z0 + 1) * cell;
        graphics.fill(x, y, x + w, y + h, fill);
        graphics.renderOutline(x, y, w, h, line);
    }

    /** The server's answer, or how to use the map while there is none. */
    private void renderLines(GuiGraphics graphics) {
        List<Component> lines = message.isEmpty()
            ? List.of(Component.translatable("claims_bridge.land.hint.claim").withStyle(ChatFormatting.GRAY), Component.translatable("claims_bridge.land.hint.unclaim").withStyle(ChatFormatting.GRAY))
            : message;
        int y = top + mapSize() + 6;
        for (Component line : lines) {
            for (FormattedCharSequence part : font.split(line, mapSize())) {
                graphics.drawString(font, part, left, y, 0xFFFFFFFF);
                y += 10;
            }
        }
    }

    private void renderPanel(GuiGraphics graphics) {
        int x = panelX();
        IClientPartyAPI party = parties().getParty();
        graphics.drawString(font, party == null ? Component.translatable("claims_bridge.party.title") : Component.translatable("claims_bridge.party.count", party.getMemberCount()), x, top, 0xFFFFFFFF);
        if (rows.isEmpty()) {
            int y = listTop() + 2;
            for (var part : font.split(Component.translatable("claims_bridge.party.none"), PANEL)) {
                graphics.drawString(font, part, x, y, 0xFFE0E0E0);
                y += font.lineHeight;
            }
            return;
        }
        for (int line = 0; line < visibleRows() && line + scroll < rows.size(); line++) {
            Row row = rows.get(line + scroll);
            int y = listTop() + line * ROW;
            int textX = x;
            graphics.fill(x, y, x + PANEL, y + ROW - 1, 0x60000000);
            if (row.player != null) {
                PlayerInfo info = online(row.player);
                PlayerFaceRenderer.draw(graphics, info == null ? DefaultPlayerSkin.get(row.player) : info.getSkin(), x + 3, y + 3, 11);
                textX += 18;
            } else {
                textX += 3;
            }
            int room = x + PANEL - textX - (row.button == null ? 2 : 54);
            graphics.drawString(font, font.substrByWidth(row.text, room).getString(), textX, y + 5, color(row.text));
        }
    }

    private static int color(Component text) {
        return text.getStyle().getColor() == null ? 0xFFFFFFFF : 0xFF000000 | text.getStyle().getColor().getValue();
    }

    @Nullable
    private int[] chunkAt(double x, double y) {
        if (x < left || y < top || x >= left + mapSize() || y >= top + mapSize()) return null;
        return new int[]{center.x - reach + (int) (x - left) / cell, center.z - reach + (int) (y - top) / cell};
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int[] chunk = chunkAt(x, y);
        if (chunk != null && button <= 1) {
            area = new int[]{chunk[0], chunk[1], chunk[0], chunk[1]};
            areaButton = button;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (area == null) return super.mouseDragged(x, y, button, dx, dy);
        int[] chunk = chunkAt(Mth.clamp(x, left, left + mapSize() - 1), Mth.clamp(y, top, top + mapSize() - 1));
        area[2] = chunk[0];
        area[3] = chunk[1];
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (area == null || button != areaButton) return super.mouseReleased(x, y, button);
        int x0 = Math.min(area[0], area[2]), z0 = Math.min(area[1], area[3]), x1 = Math.max(area[0], area[2]), z1 = Math.max(area[1], area[3]);
        area = null;
        IClientClaimsManagerAPI claims = claims();
        if (button == 0) claims.requestAreaClaim(dimension(), x0, z0, x1, z1, claims.getClaimingMode());
        else claims.requestAreaUnclaim(dimension(), x0, z0, x1, z1, claims.getClaimingMode());
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (x < panelX()) return super.mouseScrolled(x, y, scrollX, scrollY);
        scroll -= (int) Math.signum(scrollY);
        placeRows();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (super.keyPressed(key, scan, modifiers)) return true;
        if (!ClaimsBridgeClient.OPEN.matches(key, scan)) return false;
        onClose();
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void removed() {
        if (terrain != null) terrain.close();
        terrain = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
