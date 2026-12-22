package vn.moi.client.xay;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Bảng nhỏ góc trên trái khi đang xây. */
public final class XayHud {
    private static final int RONG = 170;

    private XayHud() { }

    public static void ve(DrawContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (AutoXay.trangThai == TrangThaiXay.TrangThai.TAT || mc.player == null) return;
        boolean dung = AutoXay.trangThai == TrangThaiXay.TrangThai.TAM_DUNG;
        var k = AutoXay.quet.ketQua();

        List<String> dong = new ArrayList<>();
        dong.add(dung ? "AUTO XÂY: TẠM DỪNG (B)" : "AUTO XÂY: ĐANG XÂY (B)");
        dong.add(AutoXay.tenDangXay);
        dong.add("Thời gian: " + TinhToan.thoiGian(AutoXay.tickXay / 20));
        if (k == null) {
            dong.add("Đang quét công trình...");
        } else {
            dong.add(TinhToan.phanTram(k.dung(), k.tong()) + "%  (" + k.dung() + "/" + k.tong() + " khối)");
            long con = AutoXay.tocDo.conLai(k.conLai());
            if (con >= 0) dong.add(AutoXay.tocDo.moiPhut() + " khối/phút, còn ~" + TinhToan.thoiGian(con));
            if (k.chuaTai() > 0) dong.add("Có phần chưa tải, số liệu thiếu");
            List<TinhToan.Thieu<Item>> thieu = AutoXay.vatLieuThieu();
            if (!thieu.isEmpty()) dong.add("Thiếu:");
            for (int i = 0; i < Math.min(4, thieu.size()); i++) {
                dong.add(" " + thieu.get(i).soLuong() + " × " + ten(thieu.get(i).loai()));
            }
        }

        int cao = 14 + dong.size() * 11;
        context.fill(4, 4, 4 + RONG, 4 + cao, 0xAA101B15);
        for (int i = 0; i < dong.size(); i++) {
            String chu = mc.textRenderer.trimToWidth(dong.get(i), RONG - 8);
            context.drawTextWithShadow(mc.textRenderer, chu, 8, 8 + i * 11, i == 0 && dung ? 0xFFFFD166 : 0xFF9CFFAE);
        }
        if (k != null) veThanh(context, 8, cao - 2, RONG - 8, k.dung(), k.tong());
    }

    static void veThanh(DrawContext context, int x, int y, int rong, int dung, int tong) {
        context.fill(x, y, x + rong, y + 3, 0xFF2A3A2F);
        if (tong > 0) context.fill(x, y, x + (int) ((long) rong * dung / tong), y + 3, 0xFF43D66E);
    }

    static String ten(Item vatPham) {
        return new ItemStack(vatPham).getName().getString();
    }
}
