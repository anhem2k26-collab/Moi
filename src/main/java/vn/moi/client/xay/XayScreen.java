package vn.moi.client.xay;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Bảng điều khiển Auto xây. Cao 236 px để vừa cả khi Quy mô giao diện lớn. */
public final class XayScreen extends Screen {
    private static final int CAO = 236;

    private final Screen truoc;
    private ButtonWidget lui, toi, chinh, nghi, tuiDo, theoLop, giuKhoi, tuDung, vong, datTam;
    private ButtonWidget mauVong;
    private final ButtonWidget[] banKinh = new ButtonWidget[4];
    private int trai, tren, rong;

    public XayScreen(Screen truoc) {
        super(Text.literal("Auto xây"));
        this.truoc = truoc;
    }

    @Override
    protected void init() {
        rong = Math.min(320, this.width - 16);
        trai = (this.width - rong) / 2;
        tren = Math.max(4, (this.height - CAO) / 2);
        int nua = (rong - 20) / 2, x1 = trai + 8, x2 = x1 + nua + 4;

        lui = nut("<", x1, tren + 22, 20, () -> chon(-1));
        toi = nut(">", trai + rong - 28, tren + 22, 20, () -> chon(1));
        chinh = nut("", x1, tren + 46, nua, () -> {
            if (AutoXay.trangThai == TrangThaiXay.TrangThai.TAT) AutoXay.batDau();
            else AutoXay.dung("Đã dừng xây.");
        });
        nghi = nut("", x2, tren + 46, nua, AutoXay::doiTamDung);
        tuiDo = nut("", x1, tren + 70, nua, () -> lat("allowInventory"));
        theoLop = nut("", x2, tren + 70, nua, () -> lat("buildInLayers"));
        giuKhoi = nut("", x1, tren + 94, nua, () -> lat("buildIgnoreExisting"));
        tuDung = nut("", x2, tren + 94, nua, () -> AutoXay.tuDungKhiYeu = !AutoXay.tuDungKhiYeu);
        vong = nut("", x1, tren + 118, 80, VongTron::batTat);
        datTam = nut("Đặt tâm đây", x1 + 84, tren + 118, 80, VongTron::datTam);
        mauVong = nut("", x1 + 284, tren + 118, 20, VongTron::doiMau);
        int[] buoc = {-5, -1, 1, 5};
        for (int i = 0; i < 4; i++) {
            int b = buoc[i];
            banKinh[i] = nut((b > 0 ? "+" : "") + b, x1 + 168 + i * 20 + (i > 1 ? 36 : 0), tren + 118, 20,
                    () -> VongTron.doiBanKinh(b));
        }
        nut("Quay lại", x1, tren + CAO - 24, rong - 16, this::close);
        capNhat();
    }

    private ButtonWidget nut(String chu, int x, int y, int w, Runnable viec) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(chu), b -> {
            viec.run();
            capNhat();
        }).dimensions(x, y, w, 20).build());
    }

    private void chon(int buoc) {
        int n = CauLitematica.dem();
        AutoXay.thietKe = TinhToan.chonBanDat(AutoXay.thietKe, n, buoc);
        AutoXay.quet.datLai();
    }

    private void lat(String caiDat) {
        CauBaritone.datCaiDat(caiDat, !Boolean.TRUE.equals(CauBaritone.docCaiDat(caiDat)));
    }

    private void capNhat() {
        boolean tat = AutoXay.trangThai == TrangThaiXay.TrangThai.TAT;
        boolean coBaritone = CauBaritone.daCai();
        int n = CauLitematica.dem();
        if (tat && n > 0 && AutoXay.thietKe > n) AutoXay.thietKe = 1; // bản đặt đã bị xóa bớt
        lui.active = toi.active = tat && n > 1;
        chinh.setMessage(Text.literal(tat ? "Bắt đầu xây" : "Dừng hẳn"));
        nghi.setMessage(Text.literal(AutoXay.trangThai == TrangThaiXay.TrangThai.TAM_DUNG ? "Tiếp tục" : "Tạm dừng"));
        nghi.active = !tat;
        nhan(tuiDo, "Lấy từ túi", CauBaritone.docCaiDat("allowInventory"));
        nhan(theoLop, "Xây từng lớp", CauBaritone.docCaiDat("buildInLayers"));
        nhan(giuKhoi, "Giữ khối cũ", CauBaritone.docCaiDat("buildIgnoreExisting"));
        nhan(tuDung, "Dừng khi yếu", AutoXay.tuDungKhiYeu);
        // Đổi cài đặt giữa chừng không đổi bản chụp đang xây, nên khóa lại.
        tuiDo.active = theoLop.active = giuKhoi.active = tat && coBaritone;
        vong.setMessage(Text.literal("Vòng: " + (VongTron.bat ? "BẬT" : "TẮT")));
        vong.active = datTam.active = tat;
        mauVong.setMessage(Text.literal(VongTron.mauXanh ? "Xanh" : "Đỏ"));
        mauVong.active = tat && VongTron.bat;
        for (ButtonWidget nutBanKinh : banKinh) nutBanKinh.active = tat && VongTron.bat;
    }

    private static void nhan(ButtonWidget nut, String ten, Boolean bat) {
        nut.setMessage(Text.literal(ten + ": " + (bat == null ? "?" : bat ? "CÓ" : "KHÔNG")));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        capNhat();
        context.fill(trai - 2, tren - 2, trai + rong + 2, tren + CAO + 2, 0xAA43D66E);
        context.fill(trai, tren, trai + rong, tren + CAO, 0xE6101B15);
        context.drawCenteredTextWithShadow(textRenderer, "AUTO XÂY", this.width / 2, tren + 8, 0xFF9CFFAE);

        int n = CauLitematica.dem();
        var banDat = CauLitematica.lay(AutoXay.thietKe);
        String ten = banDat == null ? "Chưa có bản đặt Litematica"
                : AutoXay.thietKe + "/" + n + " - " + banDat.ten() + (banDat.dangBat() ? "" : " (đang tắt)");
        chu(context, ten, tren + 28, this.width / 2, rong - 64, 0xFFFFFFFF);
        String loiPhuThuoc = !CauLitematica.daCai() ? "Cần Litematica và MaLiLib"
                : !CauBaritone.daCai() ? "Cần Baritone để tự xây"
                : n == 0 ? "Hãy tải và bật schematic trong Litematica" : "";
        if (!loiPhuThuoc.isEmpty()) {
            chu(context, loiPhuThuoc, tren + 38, this.width / 2, rong - 16, 0xFFFFD166);
        }

        context.drawCenteredTextWithShadow(textRenderer, "R=" + VongTron.banKinh, trai + 8 + 226, tren + 124,
                VongTron.bat ? 0xFFFF6B6B : 0xFF888888);

        var k = AutoXay.quet.ketQua();
        if (k != null) {
            chu(context, TinhToan.phanTram(k.dung(), k.tong()) + "%  -  còn " + k.conLai() + " khối, thừa "
                    + k.thua() + (k.chuaTai() > 0 ? " (chưa tải hết)" : ""), tren + 142, this.width / 2, rong - 16, 0xFFB7DCC0);
            XayHud.veThanh(context, trai + 8, tren + 153, rong - 16, k.dung(), k.tong());
            var thieu = AutoXay.vatLieuThieu();
            chu(context, thieu.isEmpty() ? "Đủ vật liệu" : "Còn thiếu " + thieu.size() + " loại:",
                    tren + 159, this.width / 2, rong - 16, thieu.isEmpty() ? 0xFF9CFFAE : 0xFFFFD166);
            for (int i = 0; i < Math.min(6, thieu.size()); i++) {
                var t = thieu.get(i);
                chu(context, t.soLuong() + " × " + XayHud.ten(t.loai()), tren + 169 + i / 2 * 10,
                        trai + rong / 4 + i % 2 * rong / 2, rong / 2 - 8, 0xFFFFFFFF);
            }
        }
        chu(context, AutoXay.thongBao, tren + 200, this.width / 2, rong - 12, 0xFFB7DCC0);
        super.render(context, mouseX, mouseY, delta);
    }

    private void chu(DrawContext context, String s, int y, int giua, int toiDa, int mau) {
        context.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(s, toiDa), giua, y, mau);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(truoc);
    }
}
