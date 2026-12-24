package dev.worldkeepers.client.story;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.worldkeepers.client.mob.Screenplay;
import dev.worldkeepers.client.ui.UiClient;
import dev.worldkeepers.client.ui.UiOptions;
import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.Scenes;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.story.StoryNet;
import dev.worldkeepers.story.Talks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class StoryClient {
    /**
     * What the server last said: {quests:[{id,name,cat,ns,why,giver,state,steps:[{id,text,have,need,done,open,pin,at:[x,y,z]}]}], tracked:"id",
     * collects:[{id,name,have,need,texts:[]}], met:["npc id"], bosses:["boss id"]}. Only started and finished quests, never future ones, and only
     * steps that are open or done. at: where the pin lies in the quest's world, missing while nobody knows.
     */
    public static JsonObject state = new JsonObject();

    private record Spot(String kind, ItemStack stack, String text, BlockPos pos) {}

    private record Line(String name, String text) {}

    private static final Deque<Line> LINES = new ArrayDeque<>();
    private static List<Spot> spots = List.of();
    private static JsonObject marks = new JsonObject();
    private static int lineAge;
    /** A warp keeps spots. The new list is sent only when the next second's json differs. */
    private static Object world;

    private static void here() {
        Object now = Minecraft.getInstance().level;
        if (now == world) return;
        spots = List.of();
        marks = new JsonObject();
        LINES.clear();
        lineAge = 0;
        world = now;
    }

    private StoryClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(StoryNet.Out.TYPE, (msg, ctx) -> receive(msg.kind(), msg.json()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> mc.execute(() -> {
            state = new JsonObject();
            marks = new JsonObject();
            spots = List.of();
            LINES.clear();
            lineAge = 0;
            world = null;
            VoteScreen.closed = "";
        }));
        ClientTickEvents.END_CLIENT_TICK.register(StoryClient::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(StoryClient::render);
        HudRenderCallback.EVENT.register((g, delta) -> line(g));
        scenes();
    }

    /** Asks the server to follow another quest. */
    public static void track(String questId) {
        JsonObject o = new JsonObject();
        o.addProperty("id", questId);
        send("track", o);
    }

    /** The quiet button for somebody who is stuck. The answer comes as a slip of paper. */
    public static void stuck() {
        send("stuck", new JsonObject());
    }

    /** "!" something new, "?" an answer is waited for, "" neither. */
    public static String mark(String npc) {
        return Content.str(marks, npc, "");
    }

    /** Somebody speaks, or is about to. */
    public static boolean talks() {
        return !LINES.isEmpty();
    }

    static void send(String kind, JsonObject data) {
        if (ClientPlayNetworking.canSend(StoryNet.In.TYPE)) ClientPlayNetworking.send(new StoryNet.In(kind, data.toString()));
    }

    static void send(String kind, String key, int value) {
        JsonObject o = new JsonObject();
        o.addProperty(key, value);
        send(kind, o);
    }

    static void sound(String name, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get(name), pitch, volume));
    }

    private static void receive(String kind, String text) {
        Minecraft mc = Minecraft.getInstance();
        here();
        if (kind.equals("spots")) {
            List<Spot> now = new ArrayList<>();
            for (var e : JsonParser.parseString(text).getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                String type = Content.str(o, "kind", ""), arg = Content.str(o, "arg", "");
                now.add(new Spot(type, type.equals("sign") ? ItemStack.EMPTY : stack(arg), arg, new BlockPos(Content.integer(o, "x", 0), Content.integer(o, "y", 0), Content.integer(o, "z", 0))));
            }
            spots = now;
            return;
        }
        JsonObject o = JsonParser.parseString(text).getAsJsonObject();
        switch (kind) {
            case "journal" -> state = o;
            case "marks" -> marks = o;
            case "talk" -> {
                if (mc.screen instanceof TalkScreen t && t.same(o)) t.page(o);
                else show(new TalkScreen(o));
            }
            case "talkend" -> {
                if (mc.screen instanceof TalkScreen) mc.setScreen(null);
            }
            case "shop" -> {
                show(new ShopScreen(o));
                sound("sfx.shop", 1, .7f);
            }
            case "vote" -> {
                if (mc.screen instanceof VoteScreen v && v.same(o)) v.update(o);
                else if (Content.flag(o, "open", false) || !VoteScreen.closed.equals(Content.str(o, "id", ""))) {
                    show(new VoteScreen(o));
                    sound("sfx.vote_open", 1, .8f);
                }
            }
            case "voted" -> {
                if (mc.screen instanceof VoteScreen v && v.same(o)) v.result(o);
                else if (!Content.str(o, "why", "").isEmpty()) mc.getToasts().addToast(new PaperToast("vote", "The vote", Content.str(o, "why", ""), List.of()));
                VoteScreen.closed = "";
            }
            case "toast" -> {
                String type = Content.str(o, "kind", "step");
                mc.getToasts().addToast(new PaperToast(type, Content.str(o, "title", ""), Content.str(o, "text", ""), Content.strings(o, "items")));
                sound(switch (type) {
                    case "start" -> "sfx.quest_new";
                    case "done", "late" -> "sfx.quest_done";
                    case "collect" -> "sfx.collect";
                    default -> "sfx.quest_step";
                }, 1, .8f);
            }
            case "say" -> LINES.add(new Line(Content.str(o, "name", ""), Content.str(o, "text", "")));
            default -> {}
        }
    }

    /** What came with the class, and how it is used. */
    public static void card(String title, String text) {
        Minecraft.getInstance().getToasts().addToast(new PaperToast("kit", title, text, List.of()));
    }

    /** A note without the server, for pictures. */
    public static void note(String kind, String title, String text, List<String> rewards) {
        Minecraft.getInstance().getToasts().addToast(new PaperToast(kind, title, text, rewards));
    }

    private static void show(net.minecraft.client.gui.screens.Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu) mc.player.closeContainer();
        mc.setScreen(screen);
    }

    /** "ns:x*4" as a stack. Paper stands in for something that does not exist. */
    static ItemStack stack(String spec) {
        String[] parts = spec.split("\\*");
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(parts[0].replaceFirst("(:.*):\\d+$", "$1").trim()));
        return new ItemStack(item == Items.AIR ? Items.PAPER : item, parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 1);
    }

    private static void tick(Minecraft mc) {
        here();
        if (mc.level == null || mc.isPaused()) return;
        if (!LINES.isEmpty() && !(mc.screen instanceof TalkScreen) && Screenplay.rises() == 0) {
            if (lineAge % 3 == 0 && lineAge * 2 < LINES.peek().text.length() && !LINES.peek().name.isEmpty()) sound("voice.talk_" + (1 + (int) (Math.random() * 4)), .9f + mc.level.random.nextFloat() * .2f, .35f);
            if (++lineAge > 50 + LINES.peek().text.length() * 3 / 2) {
                LINES.poll();
                lineAge = 0;
            }
        }
        if (mc.level.getGameTime() % 12 == 0) for (Spot s : spots) {
            if (!s.kind.equals("sign")) mc.level.addParticle(ParticleTypes.WAX_OFF, s.pos.getX() + .2 + Math.random() * .6, s.pos.getY() + .2 + Math.random() * .6, s.pos.getZ() + .2 + Math.random() * .6, 0, 1.5, 0);
        }
    }

    /** Late in the game hearts take several rows, and the armour sits on top of them. */
    public static int aboveHearts(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return 62;
        int rows = Mth.ceil((mc.player.getMaxHealth() + mc.player.getAbsorptionAmount()) / 20);
        return Math.max(62, 53 + (rows - 1) * Math.max(12 - rows, 3));
    }

    /** How far a second and third row of hearts pushes the chat up. */
    public static int hearts(Minecraft mc) {
        return mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer() || mc.player.getMaxHealth() + mc.player.getAbsorptionAmount() <= 20 ? 0 : aboveHearts(mc) - 52;
    }

    /** How far the last spoken line reached up from the lower edge, in GUI pixels, and when it was drawn. */
    private static int said;
    private static long saidAt = -100;
    private static float[] sheet;

    /** Where the sheet of whoever speaks lies, in GUI pixels, or null. */
    public static float[] sheet(Minecraft mc) {
        return lift(mc) == 0 ? null : sheet;
    }

    /** How much the chat has to go up, so that it does not lie on what somebody says. */
    public static int lift(Minecraft mc) {
        return mc.level == null || Math.abs(mc.level.getGameTime() - saidAt) > 2 ? 0 : Math.max(0, said - 34);
    }

    /** What somebody says while the player keeps walking. */
    private static void line(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        here();
        // After the name of a boss, not across it.
        if (LINES.isEmpty() || mc.screen instanceof TalkScreen || mc.options.hideGui || Screenplay.rises() > 0) return;
        Line l = LINES.peek();
        float s = UiClient.scale();
        if (UiOptions.now.largeTalk) s = ZoomScreen.whole(s * Mth.clamp(g.guiWidth() / s / 260, 1, 1.5f));
        int wide = (int) (g.guiWidth() / s), high = (int) (g.guiHeight() / s), width = Math.max(40, Math.min(280, wide - 40));
        int name = l.name.isEmpty() ? 0 : 10, height = mc.font.split(Component.literal(l.text), width - 20).size() * 10 + name + 16;
        int x = (wide - width) / 2, y = high - (int) (aboveHearts(mc) / s) - height;
        // What we show at the left edge may reach down here: then the sheet stands beside it.
        int edge = (int) Math.ceil(UiClient.beside(y * s) / s);
        if (edge > x) {
            x = edge;
            width = Math.max(100, Math.min(width, (int) (UiClient.until(y * s) / s) - 4 - x));
            height = mc.font.split(Component.literal(l.text), width - 20).size() * 10 + name + 16;
            y = high - (int) (aboveHearts(mc) / s) - height;
        }
        said = (int) (g.guiHeight() - y * s);
        sheet = new float[]{x * s, y * s, (x + width) * s, (y + height) * s};
        saidAt = mc.level.getGameTime();
        g.pose().pushPose();
        g.pose().scale(s, s, 1);
        g.pose().translate(0, 0, 2);
        Paper.slip(g, x, y, width, height, 1);
        g.pose().translate(0, 0, 1);
        if (name > 0) Paper.line(g, l.name, x + 10, y + 8, width - 20, Paper.BLUE);
        Paper.text(g, l.text.substring(0, Math.min(l.text.length(), lineAge * 2)), x + 10, y + 8 + name, width - 20, Paper.INK);
        g.pose().popPose();
    }

    private static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        here();
        PoseStack pose = ctx.matrixStack();
        if (pose == null || mc.level == null || spots.isEmpty()) return;
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false), time = mc.level.getGameTime() % 24000 + partial;
        for (Spot s : spots) {
            Vec3 at = Vec3.atCenterOf(s.pos);
            if (s.kind.equals("sign")) {
                if (at.distanceToSqr(cam) < 24 * 24) sign(pose, buffers, mc.font, s.text, at.subtract(cam), ctx.camera().getYRot());
                continue;
            }
            pose.pushPose();
            pose.translate(at.x - cam.x, at.y - cam.y - .25 + Mth.sin(time * .08f + s.pos.getX()) * .06, at.z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.5f));
            pose.scale(1.5f, 1.5f, 1.5f);
            mc.getItemRenderer().renderStatic(s.stack, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
            pose.popPose();
        }
        buffers.endBatch();
    }

    private static void sign(PoseStack pose, MultiBufferSource buffers, Font font, String text, Vec3 at, float yaw) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text), 110);
        int w = lines.stream().mapToInt(font::width).max().orElse(0) / 2 + 6, h = lines.size() * 5 + 4;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(.018f, -.018f, .018f);
        VertexConsumer v = buffers.getBuffer(RenderType.textBackground());
        quad(v, pose, -w - 1, -h - 1, w + 1, h + 1, 0, Paper.BLUE);
        quad(v, pose, -w, -h, w, h, .3f, Paper.PAPER);
        pose.translate(0, 0, .6f);
        for (int i = 0; i < lines.size(); i++) {
            font.drawInBatch(lines.get(i), -font.width(lines.get(i)) / 2f, -lines.size() * 5 + i * 10 + 1, Paper.INK, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static void quad(VertexConsumer v, PoseStack pose, float x0, float y0, float x1, float y1, float z, int argb) {
        v.addVertex(pose.last(), x0, y0, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        v.addVertex(pose.last(), x0, y1, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        v.addVertex(pose.last(), x1, y1, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        v.addVertex(pose.last(), x1, y0, z).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static void scenes() {
        dev.worldkeepers.client.ui.GoalsPage.scenes();
        Scenes.add("talk", mc -> {
            if (!Content.all("npcs").isEmpty()) {
                String id = Content.all("npcs").keySet().iterator().next();
                var server = mc.getSingleplayerServer();
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayers().getFirst();
                    WkMob npc = MobSystem.spawn(p.serverLevel(), id, p.blockPosition().offset(2, 0, 2));
                    if (npc != null) dev.worldkeepers.core.Sched.in(20, () -> Talks.open(p, id, npc.getId()));
                });
                return;
            }
            receive("talk", "{'entity':" + mc.player.getId() + ",'npc':'x:oda','name':'Oda Brenn','job':'Furnace keeper','voice':0.9,'text':\"My daughter sleeps in her coat now. The west line went cold on Tuesday, and nobody up there has asked why. Can you get the furnace running before dark?\",'ask':[{'text':'I will look at it.','icon':'!'},{'text':'What do you have for sale?','icon':'$'},{'text':'Who are you, and why is a whole city living under a sun that somebody buried on purpose?','icon':''},{'text':'Not today.','icon':''}]}");
        }, 140);
        Scenes.add("shop", mc -> receive("shop", "{'entity':" + mc.player.getId() + ",'name':'Oda Brenn','job':'Furnace keeper','trades':[['minecraft:coal*4','minecraft:copper_ingot*1'],['minecraft:copper_ingot*2','minecraft:lantern*1'],['minecraft:iron_ingot*3','minecraft:bread*6'],['minecraft:emerald*1','minecraft:golden_carrot*8'],['minecraft:paper*12','minecraft:map*1']]}"), 20);
        String options = "{'key':'keep','label':'Contain it','what':'The egg stays in the furnace. The city is warm for another hundred years.','pays':'Pell, who hears it knocking every night.','by':[%s]},{'key':'free','label':'Let it hatch','what':'The roof opens and the sun goes up where it belongs.','pays':'Sixth Street. It stands on the shell.','by':[]},{'key':'share','label':'Take turns','what':'Three nights in the furnace, four in the sky. Somebody carries it.','pays':'Bet, who sings to an empty cradle.','by':[%s]}";
        Scenes.add("vote", mc -> receive("vote", "{'id':'x:egg','question':'What happens to the egg?','alone':true,'seconds':60,'missing':1,'mine':'','options':[" + options.formatted("", "") + "]}"), 20);
        Scenes.add("votes", mc -> receive("vote", "{'id':'x:group','question':'What happens to the egg?','alone':false,'seconds':41,'missing':1,'mine':'share','options':[" + options.formatted("'Mika'", "'Dev','Robin'") + ",{'key':'other','label':'Nobody sits','what':'Break the chair and carry it out in pieces.','pays':'Everybody, a little, for good.','by':[]}]}"), 20);
        Scenes.add("vote_large", mc -> {
            UiOptions.now.largeTalk = true;
            receive("vote", "{'id':'x:egg','question':'What happens to the egg?','alone':true,'seconds':60,'missing':1,'mine':'','options':[" + options.formatted("", "") + "]}");
            if (mc.screen instanceof VoteScreen v) v.press(0);
        }, 20);
        Scenes.add("talk_large", mc -> {
            UiOptions.now.largeTalk = true;
            receive("talk", "{'entity':" + mc.player.getId() + ",'npc':'x:oda','name':'Oda Brenn','job':'Keeper of the west furnace','voice':0.9,'text':\"My daughter sleeps in her coat now. The west line went cold on Tuesday, and nobody up there has asked why. Can you get the furnace running before dark?\",'ask':[{'text':'I will look at it.','icon':'!'},{'text':'What do you have for sale?','icon':'$'},{'text':'Who are you, and what is all this about?'},{'text':'Not today.'}]}");
        }, 140);
        Scenes.add("toast", mc -> {
            mc.setScreen(null);
            UiOptions.now.largeTalk = false;
            receive("toast", "{'kind':'start','title':'The Cold Line','text':'Sixth Street has no heat, and it is getting late.','items':[]}");
            receive("toast", "{'kind':'step','title':'The Cold Line','text':'Craft a relief valve\\nAsk Pell about the noise','items':[]}");
            receive("toast", "{'kind':'done','title':'The Cold Line','text':'','items':['minecraft:copper_ingot*8','xp:200']}");
            receive("say", "{'name':'Oda Brenn','text':'There it goes. Hear that? That is Sixth Street breathing out.'}");
            BlockPos at = mc.player.blockPosition().relative(mc.player.getDirection(), 3);
            receive("spots", "[{'kind':'collect','arg':'minecraft:gold_nugget:2','x':" + at.getX() + ",'y':" + at.getY() + ",'z':" + at.getZ() + "},{'kind':'sign','arg':'MIND THE STEP. It was not there yesterday.','x':" + (at.getX() + 1) + ",'y':" + (at.getY() + 1) + ",'z':" + (at.getZ() + 1) + "}]");
        }, 50);
    }
}
