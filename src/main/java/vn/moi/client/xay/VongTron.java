package vn.moi.client.xay;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BedItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Vòng tròn đỏ: bật lên thì chỉ đặt được khối bên trong (tính theo mặt ngang, mọi độ cao). */
public final class VongTron {
    static boolean bat;
    static boolean mauXanh;
    static int banKinh = 16;
    private static int tamX, tamY, tamZ;
    private static RegistryKey<World> chieu; // vòng chỉ có tác dụng ở chiều không gian đã đặt tâm

    private VongTron() { }

    static void batTat() {
        var mc = MinecraftClient.getInstance();
        bat = !bat;
        if (bat && mc.world != null && !mc.world.getRegistryKey().equals(chieu)) datTam();
    }

    /** Đặt tâm vào chỗ đang đứng và bật vòng. */
    static void datTam() {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        BlockPos p = mc.player.getBlockPos();
        tamX = p.getX();
        tamY = p.getY();
        tamZ = p.getZ();
        chieu = mc.world.getRegistryKey();
        bat = true;
    }

    static void doiBanKinh(int buoc) {
        banKinh = Math.max(1, Math.min(128, banKinh + buoc));
    }

    static void doiMau() {
        mauXanh = !mauXanh;
    }

    public static void datLai() {
        bat = false;
        chieu = null;
    }

    /** null nếu vòng không có tác dụng ở thế giới này. */
    static TinhToan.Tron hinh(World world) {
        return bat && world.getRegistryKey().equals(chieu) ? new TinhToan.Tron(tamX, tamZ, banKinh) : null;
    }

    /** Chạy trước mọi cú bấm vào khối, kể cả của Baritone. FAIL = không gửi gì lên server. */
    public static ActionResult kiemTra(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (!world.isClient()) return ActionResult.PASS;
        TinhToan.Tron vong = hinh(world);
        ItemStack chong = player.getStackInHand(hand);
        if (vong == null || !(chong.getItem() instanceof BlockItem vatPham)) return ActionResult.PASS;

        // Mở rương, cửa, cần gạt... không phải là đặt khối (trừ khi đang lén).
        if (!player.shouldCancelInteraction()) {
            BlockState trung = world.getBlockState(hit.getBlockPos());
            var khoi = trung.getBlock();
            if (trung.createScreenHandlerFactory(world, hit.getBlockPos()) != null || khoi instanceof DoorBlock
                    || khoi instanceof TrapdoorBlock || khoi instanceof FenceGateBlock
                    || khoi instanceof ButtonBlock || khoi instanceof LeverBlock) return ActionResult.PASS;
        }

        ItemPlacementContext cho = vatPham.getPlacementContext(new ItemPlacementContext(player, hand, chong, hit));
        if (cho == null) return ActionResult.PASS; // game cũng không đặt được
        BlockPos dich = cho.getBlockPos();
        boolean trong = vong.chua(dich.getX(), dich.getZ());
        if (trong && vatPham instanceof BedItem) { // giường dài 2 ô
            BlockPos dau = dich.offset(player.getHorizontalFacing());
            trong = vong.chua(dau.getX(), dau.getZ());
        }
        if (trong) return ActionResult.PASS;
        player.sendMessage(Text.literal("[Moi] Ngoài vòng đỏ, không đặt được."), true);
        return ActionResult.FAIL;
    }

    /** Vẽ viền ở ngang chân người chơi và ở độ cao đã đặt tâm. */
    public static void ve(WorldRenderContext context) {
        var mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || hinh(mc.world) == null) return;
        Vec3d mat = context.worldState().cameraRenderState.pos;
        VertexConsumer net = context.consumers().getBuffer(RenderLayers.lines());
        MatrixStack.Entry goc = context.matrices().peek();

        int chan = mc.player.getBlockY();
        veVong(net, goc, mat, chan + 0.05);
        if (Math.abs(chan - tamY) > 1) veVong(net, goc, mat, tamY + 0.05);
    }

    private static void veVong(VertexConsumer net, MatrixStack.Entry goc, Vec3d mat, double y) {
        double r = banKinh + 0.5;
        int soDoan = Math.max(64, banKinh * 8);
        for (int i = 0; i < soDoan; i++) {
            double a = 2 * Math.PI * i / soDoan, b = 2 * Math.PI * (i + 1) / soDoan;
            // Trừ vị trí camera bằng double trước để không bị rung ở tọa độ xa.
            float x1 = (float) (tamX + 0.5 + r * Math.cos(a) - mat.x), z1 = (float) (tamZ + 0.5 + r * Math.sin(a) - mat.z);
            float x2 = (float) (tamX + 0.5 + r * Math.cos(b) - mat.x), z2 = (float) (tamZ + 0.5 + r * Math.sin(b) - mat.z);
            float dai = (float) Math.hypot(x2 - x1, z2 - z1);
            float nx = (x2 - x1) / dai, nz = (z2 - z1) / dai, cao = (float) (y - mat.y);
            int mau = mauXanh ? 0xFF20E060 : 0xFFFF2020;
            net.vertex(goc, x1, cao, z1).color(mau).normal(goc, nx, 0, nz).lineWidth(4.0F);
            net.vertex(goc, x2, cao, z2).color(mau).normal(goc, nx, 0, nz).lineWidth(4.0F);
        }
    }
}
