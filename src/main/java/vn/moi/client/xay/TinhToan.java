package vn.moi.client.xay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Phần tính toán thuần Java, không đụng tới Minecraft. */
final class TinhToan {
    private TinhToan() { }

    /** Hình hộp theo tọa độ khối, tính cả hai đầu. */
    record Hop(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        static Hop tu(int x1, int y1, int z1, int x2, int y2, int z2) {
            return new Hop(Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                    Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
        }

        long theTich() {
            return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        }
    }

    static int chonBanDat(int dangChon, int soBan, int buoc) {
        if (soBan <= 0) return 0;
        int coSo = dangChon < 1 || dangChon > soBan ? 1 : dangChon;
        return Math.floorMod(coSo - 1 + buoc, soBan) + 1;
    }

    /** Hình tròn nhìn từ trên xuống: ô (x, z) thuộc vòng nếu tâm ô cách tâm vòng không quá r + 0,5. */
    record Tron(int tamX, int tamZ, int r) {
        boolean chua(int x, int z) {
            long dx = x - tamX, dz = z - tamZ;
            return dx * dx + dz * dz <= (long) r * r + r;
        }

        /** Vòng có đè lên hình chữ nhật này không. */
        boolean cham(int minX, int minZ, int maxX, int maxZ) {
            return chua(Math.max(minX, Math.min(tamX, maxX)), Math.max(minZ, Math.min(tamZ, maxZ)));
        }

        /** Ghép hình tròn từ các hộp chữ nhật (vùng chọn cho Baritone), không chồng nhau. */
        List<Hop> cacDai(int minY, int maxY) {
            List<Hop> ds = new ArrayList<>();
            int dau = -r;
            for (int dz = -r; dz <= r; dz++) {
                if (dz < r && nua(dz + 1) == nua(dz)) continue; // gộp các hàng rộng bằng nhau
                ds.add(new Hop(tamX - nua(dz), minY, tamZ + dau, tamX + nua(dz), maxY, tamZ + dz));
                dau = dz + 1;
            }
            return ds;
        }

        private int nua(int dz) {
            return (int) Math.sqrt((double) r * r + r - (double) dz * dz);
        }
    }

    record Thieu<K>(K loai, int soLuong) { }

    /** Những thứ còn thiếu (cần - đang có), thiếu nhiều nhất đứng trước. */
    static <K> List<Thieu<K>> conThieu(Map<K, Integer> can, Map<K, Integer> co) {
        List<Thieu<K>> ds = new ArrayList<>();
        can.forEach((loai, n) -> {
            int thieu = n - co.getOrDefault(loai, 0);
            if (thieu > 0) ds.add(new Thieu<>(loai, thieu));
        });
        ds.sort(Comparator.<Thieu<K>>comparingInt(Thieu::soLuong).reversed());
        return ds;
    }

    static int phanTram(int dung, int tong) {
        return tong <= 0 ? 0 : (int) (100L * dung / tong); // làm tròn xuống: chưa xong thì chưa 100%
    }

    static String thoiGian(long giay) {
        return giay >= 3600
                ? String.format("%d:%02d:%02d", giay / 3600, giay / 60 % 60, giay % 60)
                : String.format("%02d:%02d", giay / 60, giay % 60);
    }

    /** Tốc độ đặt khối trong khoảng 60 giây gần nhất. */
    static final class TocDo {
        private final ArrayDeque<long[]> mau = new ArrayDeque<>();

        void datLai() {
            mau.clear();
        }

        void them(long giay, int dung) {
            mau.addLast(new long[]{giay, dung});
            while (mau.size() > 2 && giay - mau.peekFirst()[0] > 60) mau.removeFirst();
        }

        /** Khối mỗi phút; 0 nếu chưa đủ dữ liệu (dưới 5 giây) hoặc không tiến thêm. */
        int moiPhut() {
            if (mau.size() < 2) return 0;
            long dt = mau.peekLast()[0] - mau.peekFirst()[0];
            long dk = mau.peekLast()[1] - mau.peekFirst()[1];
            return dt < 5 || dk <= 0 ? 0 : (int) (dk * 60 / dt);
        }

        /** Số giây còn lại, hoặc -1 nếu chưa ước tính được. */
        long conLai(int soKhoi) {
            int v = moiPhut();
            return v == 0 ? -1 : soKhoi * 60L / v;
        }
    }
}
