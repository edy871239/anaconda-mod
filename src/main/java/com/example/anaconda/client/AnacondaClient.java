package com.example.anaconda.client;

import com.example.anaconda.AnacondaEntity;
import com.example.anaconda.AnacondaMod;
import com.example.anaconda.Mobs;
import com.example.anaconda.story.Story;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/** Registro de cliente, modelos, renderizadores e telas (tudo em um arquivo). */
@EventBusSubscriber(modid = AnacondaMod.MODID, value = Dist.CLIENT)
public final class AnacondaClient {
    private AnacondaClient() {}

    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "anaconda"), "main");
    public static final ModelLayerLocation CAPYBARA = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "capivara"), "main");
    public static final ModelLayerLocation HELICOPTER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "helicoptero"), "main");

    @SubscribeEvent
    public static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(Story.TargetPayload.TYPE, (payload, context) -> LocatorScreen.point(payload.pos()));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, AnacondaModel::createBodyLayer);
        event.registerLayerDefinition(CAPYBARA, CapybaraModel::createBodyLayer);
        event.registerLayerDefinition(HELICOPTER, HelicopterModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AnacondaMod.ANACONDA.get(), AnacondaRenderer::new);
        event.registerEntityRenderer(AnacondaMod.CAPIVARA.get(), CapybaraRenderer::new);
        event.registerEntityRenderer(AnacondaMod.HELICOPTER.get(), HelicopterRenderer::new);
    }

    private static boolean classicMenu;

    @SubscribeEvent
    public static void onScreenOpen(ScreenEvent.Opening event) {
        if (!classicMenu && event.getNewScreen() instanceof TitleScreen) {
            event.setNewScreen(new JungleMenuScreen());
        }
    }

    public static class AnacondaRenderState extends LivingEntityRenderState {
        public static final int SEGMENTS = 14;
        public boolean charmed;
        public int swallow;
        public final float[][] joints = new float[SEGMENTS + 1][3];
    }

    public static class AnacondaModel extends EntityModel<AnacondaRenderState> {
        private static final int SEGMENTS = AnacondaRenderState.SEGMENTS;
        private static final float LENGTH = 10.0F;

        private final ModelPart head;
        private final ModelPart tongue;
        private final ModelPart[] body = new ModelPart[SEGMENTS];

        public AnacondaModel(ModelPart root) {
            super(root);
            head = root.getChild("head");
            tongue = head.getChild("tongue");
            for (int i = 0; i < SEGMENTS; i++) body[i] = root.getChild("body" + i);
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();

            PartDefinition head = root.addOrReplaceChild("head",
                    CubeListBuilder.create().texOffs(0, 24).addBox(-7, -8, -14, 14, 8, 14),
                    PartPose.offset(0, 23, -8));
            head.addOrReplaceChild("eyes", CubeListBuilder.create()
                            .texOffs(0, 48).addBox(-7.5F, -7, -11, 2, 2, 2)
                            .texOffs(0, 48).addBox(5.5F, -7, -11, 2, 2, 2),
                    PartPose.ZERO);
            head.addOrReplaceChild("fangs", CubeListBuilder.create()
                            .texOffs(48, 48).addBox(-5, 0, -13, 1, 4, 1)
                            .texOffs(48, 48).addBox(4, 0, -13, 1, 4, 1),
                    PartPose.ZERO);
            head.addOrReplaceChild("tongue",
                    CubeListBuilder.create().texOffs(16, 48).addBox(-1, -3, -20, 2, 1, 6),
                    PartPose.ZERO);

            for (int i = 0; i < SEGMENTS; i++) {
                int width = i < 8 ? 12 : 12 - (i - 7) * 3 / 2;
                int height = i < 8 ? 10 : 10 - (i - 7);
                root.addOrReplaceChild("body" + i, CubeListBuilder.create().texOffs(0, 0)
                                .addBox(-width / 2.0F, -height, -1, width, height, (int) LENGTH + 2),
                        PartPose.offset(0, 24, -8 + i * LENGTH));
            }
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public void setupAnim(AnacondaRenderState state) {
            super.setupAnim(state);
            float[][] joints = state.joints;
            for (int i = 0; i < SEGMENTS; i++) {
                float dx = joints[i + 1][0] - joints[i][0];
                float dy = joints[i + 1][1] - joints[i][1];
                float dz = joints[i + 1][2] - joints[i][2];
                body[i].setPos(joints[i][0], joints[i][1], joints[i][2]);
                body[i].yRot = (float) Math.atan2(dx, dz);
                body[i].xRot = (float) Math.atan2(-dy, Math.sqrt(dx * dx + dz * dz));
                if (state.swallow <= 0) {
                    body[i].xScale = 1.0F;
                    body[i].yScale = 1.0F;
                }
            }
            head.setPos(joints[0][0], joints[0][1] - 1.0F, joints[0][2]);
            head.yRot = state.yRot * ((float) Math.PI / 180.0F) * 0.6F;
            head.xRot = body[0].xRot + state.xRot * ((float) Math.PI / 180.0F) * 0.6F;
            tongue.visible = state.ageInTicks % 40.0F < 8.0F;

            if (state.swallow > 0) {
                if (state.swallow < 50) head.xRot -= (float) Math.sin(state.swallow / 50.0 * Math.PI) * 1.1F;
                float bulge = Math.max(0.0F, Math.min(6.0F, (state.swallow - 30) / 15.0F));
                float breathe = 1.0F + 0.05F * (float) Math.sin(state.ageInTicks * 0.12F);
                for (int i = 0; i < SEGMENTS; i++) {
                    float size = 1.0F + 0.9F * (float) Math.exp(-(i - bulge) * (i - bulge) / 2.0F) * breathe;
                    body[i].xScale = size;
                    body[i].yScale = size;
                }
            }
        }
    }

    public static class AnacondaRenderer extends MobRenderer<AnacondaEntity, AnacondaRenderState, AnacondaModel> {
        private static final Identifier TEXTURE =
                Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "textures/entity/anaconda.png");
        private static final float SIZE = 1.8F;
        private static final double SEGMENT = 10.0 * SIZE / 16.0;

        // Buffers reutilizados: zero alocações por frame (antes: new ArrayList + dezenas de Vec3)
        private final Vec3[] path = new Vec3[AnacondaEntity.MAX_TRAIL + 4];
        private final double[] segLen = new double[AnacondaEntity.MAX_TRAIL + 4];

        public AnacondaRenderer(EntityRendererProvider.Context context) {
            super(context, new AnacondaModel(context.bakeLayer(LAYER)), 1.0F);
        }

        @Override
        public AnacondaRenderState createRenderState() {
            return new AnacondaRenderState();
        }

        @Override
        public void extractRenderState(AnacondaEntity entity, AnacondaRenderState state, float partialTick) {
            super.extractRenderState(entity, state, partialTick);

            double yaw = Math.toRadians(state.bodyRot);
            double sin = Math.sin(yaw);
            double cos = Math.cos(yaw);
            Vec3 origin = entity.getPosition(partialTick);

            int count = 0;
            path[count++] = new Vec3(origin.x - sin * 0.75, origin.y, origin.z + cos * 0.75);
            path[count++] = origin;
            for (Vec3 point : entity.trail) {
                if (count > 2 || point.distanceToSqr(origin) > 0.06) path[count++] = point;
                if (count >= path.length - 1) break;
            }
            Vec3 tail = path[count - 1];
            path[count++] = new Vec3(tail.x + sin * 20.0, tail.y, tail.z - cos * 20.0);
            for (int i = 0; i < count - 1; i++) segLen[i] = path[i].distanceTo(path[i + 1]);

            float scale = 16.0F / SIZE;
            int index = 0;
            double before = 0;
            for (int i = 0; i <= AnacondaRenderState.SEGMENTS; i++) {
                double wanted = i * SEGMENT;
                while (index < count - 2 && before + segLen[index] < wanted) {
                    before += segLen[index++];
                }
                Vec3 a = path[index];
                Vec3 b = path[index + 1];
                double length = segLen[index];
                double t = length < 1.0E-4 ? 0.0 : (wanted - before) / length;
                double px = a.x + (b.x - a.x) * t;
                double py = a.y + (b.y - a.y) * t;
                double pz = a.z + (b.z - a.z) * t;

                double sdx = -(b.z - a.z);
                double sdz = b.x - a.x;
                double slen = Math.sqrt(sdx * sdx + sdz * sdz);
                double sideX = slen > 1.0E-4 ? sdx / slen : 0.0;
                double sideZ = slen > 1.0E-4 ? sdz / slen : 0.0;
                double fade = Math.min(1.0, i / 4.0);
                double wave = Math.sin((entity.travelled - wanted) * 1.4 + state.ageInTicks * 0.03) * 0.35 * fade;

                double ox = px + sideX * wave - origin.x;
                double oy = py - origin.y;
                double oz = pz + sideZ * wave - origin.z;
                state.joints[i][0] = (float) (ox * cos + oz * sin) * scale;
                state.joints[i][1] = 24.0F - (float) oy * scale;
                state.joints[i][2] = (float) (ox * sin - oz * cos) * scale;
            }
            state.charmed = entity.isCharmed();
            state.swallow = entity.getSwallowTicks();
            if (state.charmed) raise(state);
        }

        private static void raise(AnacondaRenderState state) {
            float sway = (float) Math.sin(state.ageInTicks * 0.15F) * 7.0F;
            for (int i = 0; i < 5; i++) {
                state.joints[i][0] += sway * (5 - i) / 5.0F;
                state.joints[i][1] -= (5 - i) * 6.0F;
            }
        }

        @Override
        public Identifier getTextureLocation(AnacondaRenderState state) {
            return TEXTURE;
        }

        @Override
        protected void scale(AnacondaRenderState state, PoseStack poseStack) {
            poseStack.scale(SIZE, SIZE, SIZE);
        }

        @Override
        protected AABB getBoundingBoxForCulling(AnacondaEntity entity) {
            return super.getBoundingBoxForCulling(entity).inflate(15.0);
        }
    }

    public static class CapybaraModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart head;
        private final ModelPart[] legs = new ModelPart[4];

        public CapybaraModel(ModelPart root) {
            super(root);
            head = root.getChild("head");
            for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -5, -8, 10, 9, 16),
                    PartPose.offset(0, 15, 0));
            PartDefinition head = root.addOrReplaceChild("head",
                    CubeListBuilder.create().texOffs(0, 28).addBox(-4, -5, -8, 8, 7, 9), PartPose.offset(0, 12, -7));
            head.addOrReplaceChild("ears", CubeListBuilder.create()
                            .texOffs(36, 28).addBox(-4, -7, -2, 2, 2, 1)
                            .texOffs(36, 28).addBox(2, -7, -2, 2, 2, 1),
                    PartPose.ZERO);
            for (int i = 0; i < 4; i++) {
                root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(44, 28).addBox(-1.5F, 0, -1.5F, 3, 5, 3),
                        PartPose.offset(i % 2 == 0 ? -3 : 3, 19, i < 2 ? -5 : 6));
            }
            return LayerDefinition.create(mesh, 64, 64);
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            head.yRot = state.yRot * ((float) Math.PI / 180.0F);
            head.xRot = state.xRot * ((float) Math.PI / 180.0F);
            for (int i = 0; i < 4; i++) {
                float phase = i == 0 || i == 3 ? 0.0F : (float) Math.PI;
                legs[i].xRot = (float) Math.cos(state.walkAnimationPos * 0.66F + phase) * state.walkAnimationSpeed;
            }
        }
    }

    public static class CapybaraRenderer extends MobRenderer<Mobs.CapybaraEntity, LivingEntityRenderState, CapybaraModel> {
        private static final Identifier TEXTURE =
                Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "textures/entity/capivara.png");

        public CapybaraRenderer(EntityRendererProvider.Context context) {
            super(context, new CapybaraModel(context.bakeLayer(CAPYBARA)), 0.5F);
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return TEXTURE;
        }
    }

    public static class HelicopterModel extends EntityModel<LivingEntityRenderState> {
        private final ModelPart rotor;
        private final ModelPart tailRotor;

        public HelicopterModel(ModelPart root) {
            super(root);
            rotor = root.getChild("rotor");
            tailRotor = root.getChild("tail_rotor");
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            root.addOrReplaceChild("body", CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-12, 18, -16, 24, 3, 30)
                            .texOffs(0, 0).addBox(-12, -10, -12, 24, 3, 24)
                            .texOffs(0, 40).addBox(-12, -7, -12, 2, 25, 2)
                            .texOffs(0, 40).addBox(10, -7, -12, 2, 25, 2)
                            .texOffs(0, 40).addBox(-12, -7, 10, 2, 25, 2)
                            .texOffs(0, 40).addBox(10, -7, 10, 2, 25, 2)
                            .texOffs(0, 0).addBox(-12, 10, -18, 24, 8, 2)
                            .texOffs(0, 40).addBox(-2, 2, 14, 4, 4, 32)
                            .texOffs(0, 40).addBox(-1, -8, 44, 2, 12, 4)
                            .texOffs(0, 40).addBox(-12, 22, -16, 2, 2, 30)
                            .texOffs(0, 40).addBox(10, 22, -16, 2, 2, 30),
                    PartPose.ZERO);
            root.addOrReplaceChild("rotor", CubeListBuilder.create()
                            .texOffs(0, 80).addBox(-40, -1, -2, 80, 1, 4)
                            .texOffs(0, 88).addBox(-2, -1, -40, 4, 1, 80)
                            .texOffs(0, 40).addBox(-1.5F, 0, -1.5F, 3, 4, 3),
                    PartPose.offset(0, -14, 0));
            root.addOrReplaceChild("tail_rotor", CubeListBuilder.create().texOffs(0, 40).addBox(0, -8, -1, 1, 16, 2),
                    PartPose.offset(2, 0, 46));
            return LayerDefinition.create(mesh, 256, 256);
        }

        @Override
        public void setupAnim(LivingEntityRenderState state) {
            super.setupAnim(state);
            rotor.yRot = state.ageInTicks * 1.3F;
            tailRotor.xRot = state.ageInTicks * 1.8F;
        }
    }

    public static class HelicopterRenderer extends MobRenderer<Mobs.HelicopterEntity, LivingEntityRenderState, HelicopterModel> {
        private static final Identifier TEXTURE =
                Identifier.fromNamespaceAndPath(AnacondaMod.MODID, "textures/entity/helicoptero.png");

        public HelicopterRenderer(EntityRendererProvider.Context context) {
            super(context, new HelicopterModel(context.bakeLayer(HELICOPTER)), 1.5F);
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return TEXTURE;
        }
    }

    /** Tela inicial: mata à noite, chuva e dois olhos observando. */
    public static class JungleMenuScreen extends Screen {
        private JungleMenuScreen() {
            super(Component.literal("Espécime 15"));
        }

        @Override
        protected void init() {
            int left = width / 2 - 90;
            int top = height / 2;
            addRenderableWidget(Button.builder(Component.literal("Entrar na mata"),
                            button -> Minecraft.getInstance().setScreenAndShow(new SelectWorldScreen(this)))
                    .bounds(left, top, 180, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Menu clássico e opções"), button -> {
                classicMenu = true;
                Minecraft.getInstance().setScreenAndShow(new TitleScreen());
            }).bounds(left, top + 24, 180, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Sair"), button -> Minecraft.getInstance().stop())
                    .bounds(left, top + 48, 180, 20).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            long time = System.currentTimeMillis();
            for (int y = 0; y < height; y += 8) {
                int shade = y * 30 / Math.max(1, height);
                graphics.fill(0, y, width, y + 8, 0xFF000000 | (6 << 16) | ((14 + shade) << 8) | (16 + shade / 2));
            }
            for (int layer = 0; layer < 2; layer++) {
                int color = layer == 0 ? 0xFF0B1F14 : 0xFF040C07;
                for (int x = layer * 23; x < width + 40; x += 46) {
                    int top = height / 4 + layer * 40 + (x * 37 % 41);
                    graphics.fill(x - 4, top, x + 4, height, color);
                    for (int r = 0; r < 4; r++) {
                        graphics.fill(x - 26 + r * 6, top - r * 7, x + 26 - r * 6, top - r * 7 + 8, color);
                    }
                }
            }
            long cycle = time % 9000;
            if (cycle > 2500 && (cycle < 5200 || cycle > 5400) && cycle < 8000) {
                int x = width - 70;
                int y = height - 45;
                for (int eye : new int[] {0, 26}) {
                    graphics.fill(x + eye, y, x + eye + 10, y + 5, 0xFFE8C020);
                    graphics.fill(x + eye + 4, y, x + eye + 6, y + 5, 0xFF100800);
                }
            }
            for (int i = 0; i < 90; i++) {
                int x = (i * 97) % Math.max(1, width);
                int y = (int) ((i * 53 + time / 3) % Math.max(1, height));
                graphics.fill(x, y, x + 1, y + 7, 0x506A90A0);
            }
            graphics.centeredText(font, "E S P É C I M E   1 5", width / 2, height / 2 - 50, 0xFFE04040);
            graphics.centeredText(font, "Algo na Amazônia está te esperando", width / 2, height / 2 - 34, 0xFF9AB8A0);
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }
    }

    public static class LocatorScreen extends Screen {
        private static final String[] OPTIONS =
                {"Casinha", "Acampamento", "Amazônia", "Espécime 15", "Laboratório [3 fotos]"};
        private static final String[][] ICONS = {
                {"....#....", "...###...", "..#####..", ".#######.", "#########", ".##...##.", ".##...##.", ".##...##.", "........."},
                {".........", "....#....", "...###...", "...#.#...", "..##.##..", "..#...#..", ".##...##.", "#########", "........."},
                {"..#####..", ".#######.", "#########", ".#######.", "...###...", "....#....", "....#....", "...###...", "........."},
                {"..####...", ".#....#..", ".#.......", "..###....", ".....##..", ".......#.", ".#....#..", "..####...", "........."},
                {"...###...", "....#....", "....#....", "...#.#...", "..#...#..", ".#######.", ".#######.", "..#####..", "........."}};

        private static BlockPos target = BlockPos.ZERO;
        private int selected = -1;
        private float needle;

        private LocatorScreen() {
            super(Component.literal("Localizador"));
        }

        public static void open() {
            target = BlockPos.ZERO;
            Minecraft.getInstance().setScreenAndShow(new LocatorScreen());
        }

        public static void point(BlockPos pos) {
            target = pos;
        }

        @Override
        protected void init() {
            int left = width / 2 - 140;
            int top = height / 2 - 65;
            for (int i = 0; i < OPTIONS.length; i++) {
                int option = i;
                addRenderableWidget(Button.builder(Component.literal(OPTIONS[i]), button -> {
                    selected = option;
                    target = BlockPos.ZERO;
                    ClientPacketDistributor.sendToServer(new Story.ChooseTargetPayload(option));
                }).bounds(left, top + i * 22, 130, 20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("Fechar"), button -> onClose())
                    .bounds(left, top + OPTIONS.length * 22 + 6, 130, 20).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int cx = width / 2 + 70;
            int cy = height / 2 - 10;
            graphics.fill(width / 2 - 150, height / 2 - 90, width / 2 + 150, height / 2 + 85, 0xE0101C14);
            graphics.centeredText(font, "LOCALIZADOR  -  CENTRAL", width / 2, height / 2 - 82, 0xFF7CFFB0);
            for (int y = -55; y <= 55; y++) {
                int half = (int) Math.sqrt(55 * 55 - y * y);
                graphics.fill(cx - half, cy + y, cx + half, cy + y + 1, 0xFF06120A);
                graphics.fill(cx - half - 2, cy + y, cx - half, cy + y + 1, 0xFF4A7A58);
                graphics.fill(cx + half, cy + y, cx + half + 2, cy + y + 1, 0xFF4A7A58);
            }
            graphics.centeredText(font, "frente", cx, cy - 50, 0xFF4A7A58);

            if (selected >= 0) {
                String[] icon = ICONS[selected];
                for (int y = 0; y < 9; y++) {
                    for (int x = 0; x < 9; x++) {
                        if (icon[y].charAt(x) == '#') {
                            graphics.fill(cx - 9 + x * 2, cy + 14 + y * 2, cx - 7 + x * 2, cy + 16 + y * 2, 0xFFD8C878);
                        }
                    }
                }
            }

            var player = Minecraft.getInstance().player;
            String info = selected < 0 ? "Escolha um destino" : "Sem sinal";
            float wanted = needle + 7.0F;
            if (player != null && !target.equals(BlockPos.ZERO)) {
                double dx = target.getX() + 0.5 - player.getX();
                double dz = target.getZ() + 0.5 - player.getZ();
                wanted = (float) Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot();
                info = (int) Math.sqrt(dx * dx + dz * dz) + " blocos";
            }
            float turn = ((wanted - needle) % 360.0F + 540.0F) % 360.0F - 180.0F;
            needle += turn * 0.15F;
            double angle = Math.toRadians(needle);
            for (int r = -14; r <= 42; r += 2) {
                int x = cx + (int) Math.round(Math.sin(angle) * r);
                int y = cy - (int) Math.round(Math.cos(angle) * r);
                int size = r > 34 ? 3 : 2;
                graphics.fill(x - size, y - size, x + size, y + size, r > 0 ? 0xFFE04040 : 0xFF909090);
            }
            graphics.centeredText(font, info, cx, cy + 62, 0xFFFFFFFF);
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
