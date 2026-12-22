package vn.moi.client.xay;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import net.fabricmc.loader.api.FabricLoader;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Điều khiển việc tự xây: bắt đầu, tạm dừng, theo dõi, báo khi xong. */
public final class AutoXay {
    private static final float MAU_THAP = 8.0F; // 4 tim
    private static final int DOI_THAP = 6;      // 3 đùi gà

    static TrangThaiXay.TrangThai trangThai = TrangThaiXay.TrangThai.TAT;
    static int thietKe = 1;
    static boolean tuDungKhiYeu = true;
    static String tenDangXay = "";
    static String thongBao = "";
    static long tickXay;
    static final QuetCongTrinh quet = new QuetCongTrinh();
    static final TinhToan.TocDo tocDo = new TinhToan.TocDo();

    private static World theGioiLucBatDau;
    private static int tickTuLucBatDau;
    private static boolean daCanhBaoYeu;
    private static boolean baritoneTuDung;
    private static boolean choQuetCuoi;

    private AutoXay() { }

    static void batDau() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || trangThai != TrangThaiXay.TrangThai.TAT) return;
        String loi = lyDoKhongXayDuoc(mc);
        if (loi != null) {
            bao(loi);
            return;
        }
        var banDat = CauLitematica.lay(thietKe);
        if (banDat == null) {
            bao(CauLitematica.loi() == null ? "Không thể đọc schematic đang chọn." : CauLitematica.loi());
            return;
        }
        tenDangXay = banDat.ten();
        TinhToan.Tron vong = VongTron.hinh(mc.world);
        boolean daGui = vong == null
                ? CauBaritone.lenh("litematica " + thietKe)
                : CauBaritone.xayTrongVung(thietKe, vungXay(vong, banDat.hop()));
        if (!daGui) {
            bao(vong != null && CauBaritone.loiVung() != null
                    ? CauBaritone.loiVung() : "Không gửi được lệnh cho Baritone.");
            return;
        }
        trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.BAT_DAU);
        theGioiLucBatDau = mc.world;
        tickXay = 0;
        tickTuLucBatDau = 0;
        daCanhBaoYeu = false;
        baritoneTuDung = false;
        choQuetCuoi = false;
        quet.datLai();
        tocDo.datLai();
        bao("Bắt đầu xây: " + tenDangXay);
    }

    /** null nếu mọi thứ ổn. */
    private static String lyDoKhongXayDuoc(MinecraftClient mc) {
        if (!CauBaritone.daCai()) return "Chưa cài Baritone.";
        if (!CauLitematica.daCai()) return "Chưa cài Litematica.";
        if (!FabricLoader.getInstance().isModLoaded("malilib")) return "Chưa cài MaLiLib (phụ thuộc của Litematica).";
        var banDat = CauLitematica.lay(thietKe);
        if (banDat == null) {
            return CauLitematica.loi() == null
                    ? "Không tìm thấy bản đặt số " + thietKe + " trong Litematica." : CauLitematica.loi();
        }
        if (!banDat.dangBat() || banDat.hop().isEmpty()) return "Bản đặt đang bị tắt trong Litematica.";
        World mau = CauLitematica.theGioiThietKe();
        if (mau == null) return "Litematica chưa nạp bản thiết kế.";
        TinhToan.Tron vong = VongTron.hinh(mc.world);
        if (vong != null && banDat.hop().stream()
                .noneMatch(h -> vong.cham(h.minX(), h.minZ(), h.maxX(), h.maxZ()))) {
            return "Vòng đỏ không chạm tới bản thiết kế.";
        }
        // Baritone đọc khối chưa tải thành "không khí": sẽ bỏ sót, thậm chí phá nhầm khối có sẵn.
        for (var h : banDat.hop()) {
            for (int cx = h.minX() >> 4; cx <= h.maxX() >> 4; cx++) {
                for (int cz = h.minZ() >> 4; cz <= h.maxZ() >> 4; cz++) {
                    if (vong != null && !vong.cham(cx << 4, cz << 4, (cx << 4) + 15, (cz << 4) + 15)) continue;
                    if (!mc.world.isChunkLoaded(cx, cz) || !mau.isChunkLoaded(cx, cz)) {
                        return "Công trình chưa tải hết. Lại gần giữa công trình hoặc tăng Kh.cách kết xuất.";
                    }
                }
            }
        }
        return null;
    }

    /** Phần hình trụ (vòng đỏ) nằm trong chiều cao của công trình. */
    private static List<TinhToan.Hop> vungXay(TinhToan.Tron vong, List<TinhToan.Hop> hop) {
        int minY = hop.stream().mapToInt(TinhToan.Hop::minY).min().orElse(0);
        int maxY = hop.stream().mapToInt(TinhToan.Hop::maxY).max().orElse(0);
        return vong.cacDai(minY, maxY);
    }

    static void tamDung(String lyDo) {
        if (trangThai != TrangThaiXay.TrangThai.DANG_XAY || !CauBaritone.lenh("pause")) return;
        trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.TAM_DUNG);
        bao("Tạm dừng" + (lyDo.isEmpty() ? "." : ": " + lyDo));
    }

    static void tiepTuc() {
        if (trangThai != TrangThaiXay.TrangThai.TAM_DUNG || !CauBaritone.lenh("resume")) return;
        trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.TIEP_TUC);
        baritoneTuDung = false;
        bao("Tiếp tục xây.");
    }

    public static void doiTamDung() {
        if (trangThai == TrangThaiXay.TrangThai.DANG_XAY) tamDung("");
        else tiepTuc();
    }

    static void dung(String lyDo) {
        if (trangThai == TrangThaiXay.TrangThai.TAT) return;
        if (!CauBaritone.lenh("stop")) {
            bao("Không thể gửi lệnh dừng Baritone; vòng an toàn vẫn được giữ.");
            return;
        }
        CauBaritone.giaiPhongVung();
        trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.DUNG);
        choQuetCuoi = false;
        bao(lyDo);
    }

    /** Khi rời server/thế giới: quên trạng thái, không gửi lệnh nào. */
    public static void datLai() {
        CauBaritone.giaiPhongVung();
        trangThai = TrangThaiXay.TrangThai.TAT;
        theGioiLucBatDau = null;
        thongBao = "";
        choQuetCuoi = false;
        quet.datLai();
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (trangThai == TrangThaiXay.TrangThai.TAT) {
            // Chỉ quét để xem trước khi đang mở bảng Auto xây.
            if (mc.currentScreen instanceof XayScreen) quetMotChut(mc);
            return;
        }
        if (mc.world != theGioiLucBatDau) {
            dung("Đã đổi thế giới nên dừng xây.");
            return;
        }
        if (mc.player.getHealth() <= 0) {
            dung("Bạn đã chết nên dừng xây.");
            return;
        }
        boolean yeu = mc.player.getHealth() <= MAU_THAP
                || mc.player.getHungerManager().getFoodLevel() <= DOI_THAP;
        if (!yeu) daCanhBaoYeu = false;
        else if (tuDungKhiYeu && !daCanhBaoYeu && trangThai == TrangThaiXay.TrangThai.DANG_XAY) {
            daCanhBaoYeu = true; // chỉ tự dừng một lần, bấm tiếp tục thì không dừng lại ngay
            tamDung("máu hoặc thức ăn đang thấp!");
        }
        if (trangThai == TrangThaiXay.TrangThai.DANG_XAY) tickXay++;

        boolean xongLuot = quetMotChut(mc);
        if (xongLuot) tocDo.them(tickXay / 20, quet.ketQua().dung());

        if (++tickTuLucBatDau < 20) return; // chờ Baritone nhận lệnh
        CauBaritone.Builder b = CauBaritone.builder();
        if (b != null) {
            if (!b.dangChay()) {
                if (!choQuetCuoi) {
                    quet.datLai();
                    choQuetCuoi = true;
                } else if (xongLuot) {
                    ketThuc(mc);
                }
            } else if (b.tamDung() && trangThai == TrangThaiXay.TrangThai.DANG_XAY) {
                trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.TAM_DUNG);
                baritoneTuDung = true;
                bao("Baritone tự tạm dừng, thường là thiếu khối. Bổ sung rồi bấm Tiếp tục.");
            } else if (!b.tamDung() && baritoneTuDung) {
                trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.TIEP_TUC); // người chơi tự gõ #resume
                baritoneTuDung = false;
            }
        } else if (xongLuot && hoanTat(quet.ketQua())) {
            trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.DUNG);
            baoXong(mc);
        }
    }

    private static boolean quetMotChut(MinecraftClient mc) {
        var banDat = CauLitematica.lay(thietKe);
        World mau = banDat == null ? null : CauLitematica.theGioiThietKe();
        if (mau == null || !banDat.dangBat()) {
            quet.datLai();
            return false;
        }
        return quet.tick(mc.world, mau, banDat.hop(), VongTron.hinh(mc.world),
                Boolean.TRUE.equals(CauBaritone.docCaiDat("buildIgnoreExisting")));
    }

    private static boolean hoanTat(QuetCongTrinh.KetQua k) {
        boolean giuKhoi = Boolean.TRUE.equals(CauBaritone.docCaiDat("buildIgnoreExisting"));
        return k.tong() > 0 && k.conLai() == 0 && k.chuaTai() == 0 && (giuKhoi || k.thua() == 0);
    }

    /** Baritone đã nghỉ: quét lại một lượt đầy đủ rồi mới báo, để số liệu không cũ. */
    private static void ketThuc(MinecraftClient mc) {
        CauBaritone.giaiPhongVung();
        trangThai = TrangThaiXay.chuyen(trangThai, TrangThaiXay.Lenh.DUNG);
        choQuetCuoi = false;
        var banDat = CauLitematica.lay(thietKe);
        var k = quet.ketQua();
        if (banDat == null || k == null || banDat.hop().isEmpty()) {
            bao("Baritone đã dừng.");
            return;
        }
        if (hoanTat(k) && k.chuaTai() == 0) baoXong(mc);
        else bao("Baritone đã dừng. Còn " + k.conLai() + " khối chưa đúng"
                + (k.chuaTai() > 0 ? " (có phần chưa tải)." : "."));
    }

    private static void baoXong(MinecraftClient mc) {
        bao("Xây xong " + tenDangXay + " sau " + TinhToan.thoiGian(tickXay / 20) + "!");
        mc.player.playSound(SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0F, 1.0F);
    }

    /** Toàn bộ vật phẩm đang mang theo. */
    static Map<Item, Integer> dangCo() {
        Map<Item, Integer> co = new HashMap<>();
        var player = MinecraftClient.getInstance().player;
        if (player == null) return co;
        var tui = player.getInventory();
        for (int i = 0; i < tui.size(); i++) {
            var chong = tui.getStack(i);
            if (!chong.isEmpty()) co.merge(chong.getItem(), chong.getCount(), Integer::sum);
        }
        return co;
    }

    static List<TinhToan.Thieu<Item>> vatLieuThieu() {
        var k = quet.ketQua();
        return k == null ? List.of() : TinhToan.conThieu(k.canThem(), dangCo());
    }

    private static void bao(String noiDung) {
        thongBao = noiDung;
        var player = MinecraftClient.getInstance().player;
        if (player != null) player.sendMessage(Text.literal("[Moi] " + noiDung), false);
    }
}
