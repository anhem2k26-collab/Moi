package vn.moi.client.xay;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Đọc bản đặt (placement) của Litematica bằng reflection, không cần thư viện lúc build. */
final class CauLitematica {
    record BanDat(String ten, boolean dangBat, List<TinhToan.Hop> hop) { }

    private static final Logger LOGGER = LoggerFactory.getLogger("Moi/Litematica");
    private static boolean daGhiLoi;
    private static String loi;

    private CauLitematica() { }

    static boolean daCai() {
        return FabricLoader.getInstance().isModLoaded("litematica");
    }

    static String loi() {
        return loi;
    }

    private static void ghiLoi(String noiDung, Throwable e) {
        loi = noiDung;
        if (!daGhiLoi) {
            LOGGER.warn(noiDung, e);
            daGhiLoi = true;
        }
    }

    /** Cùng thứ tự với lệnh "litematica N" của Baritone. */
    private static List<?> danhSach() throws ReflectiveOperationException {
        Object quanLy = Class.forName("fi.dy.masa.litematica.data.DataManager")
                .getMethod("getSchematicPlacementManager").invoke(null);
        return (List<?>) quanLy.getClass().getMethod("getAllSchematicsPlacements").invoke(quanLy);
    }

    static int dem() {
        if (!daCai()) {
            loi = "Litematica chưa được cài đặt.";
            return 0;
        }
        try {
            int n = danhSach().size();
            loi = null;
            daGhiLoi = false;
            return n;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            ghiLoi("Không thể đọc danh sách schematic từ Litematica.", e);
            return 0;
        }
    }

    /** @param so đếm từ 1. Trả về null nếu không có hoặc không đọc được. */
    static BanDat lay(int so) {
        if (!daCai()) return null;
        try {
            List<?> ds = danhSach();
            if (so < 1 || so > ds.size()) {
                loi = "Không tìm thấy schematic số " + so + ".";
                return null;
            }
            Object p = ds.get(so - 1);
            Class<?> kieu = p.getClass();
            String ten = (String) kieu.getMethod("getName").invoke(p);
            boolean bat = (Boolean) kieu.getMethod("isEnabled").invoke(p);

            Method layHop = Arrays.stream(kieu.getMethods())
                    .filter(m -> m.getName().equals("getSubRegionBoxes") && m.getParameterCount() == 1)
                    .findFirst().orElseThrow(NoSuchMethodException::new);
            Object yeuCau = Arrays.stream(layHop.getParameterTypes()[0].getEnumConstants())
                    .filter(c -> ((Enum<?>) c).name().equals("PLACEMENT_ENABLED"))
                    .findFirst().orElseThrow(NoSuchFieldException::new);

            List<TinhToan.Hop> hop = new ArrayList<>();
            for (Object b : ((Map<?, ?>) layHop.invoke(p, yeuCau)).values()) {
                BlockPos a = (BlockPos) b.getClass().getMethod("getPos1").invoke(b);
                BlockPos z = (BlockPos) b.getClass().getMethod("getPos2").invoke(b);
                hop.add(TinhToan.Hop.tu(a.getX(), a.getY(), a.getZ(), z.getX(), z.getY(), z.getZ()));
            }
            loi = null;
            daGhiLoi = false;
            return new BanDat(ten, bat, hop);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            ghiLoi("Không thể đọc schematic placement từ Litematica.", e);
            return null;
        }
    }

    /** Thế giới "bóng mờ" của Litematica, cũng là nơi Baritone đọc khối cần xây. */
    static World theGioiThietKe() {
        try {
            return (World) Class.forName("fi.dy.masa.litematica.world.SchematicWorldHandler")
                    .getMethod("getSchematicWorld").invoke(null);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            ghiLoi("Không thể truy cập thế giới schematic của Litematica.", e);
            return null;
        }
    }
}
