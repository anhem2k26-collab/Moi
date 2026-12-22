package vn.moi.client.xay;

import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** So thế giới thật với bản thiết kế, mỗi tick một ít để không giật hình. */
final class QuetCongTrinh {
    private static final int MOI_TICK = 4096;

    /** tong/dung: khối cần đặt và đã đúng; thua: khối nằm ở chỗ đáng lẽ trống. */
    record KetQua(int tong, int dung, int thua, int chuaTai, Map<Item, Integer> canThem) {
        int conLai() {
            return tong - dung;
        }
    }

    private final BlockPos.Mutable viTri = new BlockPos.Mutable();
    private List<TinhToan.Hop> cacHop = List.of();
    private Map<Item, Integer> can = new HashMap<>();
    private int chiSoHop, tong, dung, thua, chuaTai;
    private long o;
    private KetQua ketQua;
    private TinhToan.Tron tron; // null = không giới hạn
    private boolean giuKhoi;

    KetQua ketQua() {
        return ketQua;
    }

    void datLai() {
        cacHop = List.of();
        ketQua = null;
        batDauLuot();
    }

    /** @return true nếu vừa quét xong trọn một lượt. */
    boolean tick(World that, World mau, List<TinhToan.Hop> hop, TinhToan.Tron vong, boolean giuKhoiCu) {
        if (!hop.equals(cacHop) || !Objects.equals(vong, tron) || giuKhoiCu != giuKhoi) {
            datLai();
            cacHop = List.copyOf(hop);
            tron = vong;
            giuKhoi = giuKhoiCu;
        }
        for (int i = 0; i < MOI_TICK && chiSoHop < cacHop.size(); i++) {
            TinhToan.Hop h = cacHop.get(chiSoHop);
            int rong = h.maxX() - h.minX() + 1, dai = h.maxZ() - h.minZ() + 1;
            xet(that, mau, h.minX() + (int) (o % rong), h.minY() + (int) (o / rong / dai),
                    h.minZ() + (int) (o / rong % dai));
            if (++o >= h.theTich()) {
                o = 0;
                chiSoHop++;
            }
        }
        if (cacHop.isEmpty() || chiSoHop < cacHop.size()) return false;
        ketQua = new KetQua(tong, dung, thua, chuaTai, Map.copyOf(can));
        batDauLuot();
        return true;
    }

    private void batDauLuot() {
        can = new HashMap<>();
        chiSoHop = tong = dung = thua = chuaTai = 0;
        o = 0;
    }

    private void xet(World that, World mau, int x, int y, int z) {
        if (tron != null && !tron.chua(x, z)) return;
        if (!that.isChunkLoaded(x >> 4, z >> 4) || !mau.isChunkLoaded(x >> 4, z >> 4)) {
            chuaTai++;
            return;
        }
        viTri.set(x, y, z);
        BlockState muon = mau.getBlockState(viTri);
        BlockState co = that.getBlockState(viTri);
        if (muon.isAir()) {
            if (!co.isAir()) thua++;
            return;
        }
        // Cửa, cây cao, giường chiếm 2 ô nhưng chỉ tốn 1 vật phẩm.
        if (muon.contains(Properties.DOUBLE_BLOCK_HALF)
                && muon.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return;
        if (muon.contains(Properties.BED_PART) && muon.get(Properties.BED_PART) == BedPart.HEAD) return;

        tong++;
        boolean phien = muon.contains(Properties.SLAB_TYPE);
        if (co.equals(muon)) {
            dung++;
            return;
        }
        if (giuKhoi && !co.isAir()) {
            dung++;
            return;
        }
        Item vatPham = muon.getBlock().asItem();
        if (vatPham != Items.AIR) {
            int n = phien && muon.get(Properties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
            can.merge(vatPham, n, Integer::sum);
        }
    }
}
