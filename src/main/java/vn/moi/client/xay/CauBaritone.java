package vn.moi.client.xay;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Nói chuyện với Baritone. Bản "api" được gọi trực tiếp (không đụng tới chat).
 * Bản "standalone" bị làm rối tên nên phải gửi lệnh # qua chat như trước.
 */
final class CauBaritone {
    record Builder(boolean dangChay, boolean tamDung) { }

    private static final Map<String, Boolean> daGui = new HashMap<>();
    private static final Logger LOGGER = LoggerFactory.getLogger("Moi/Baritone");
    private static BuildScope buildScope;
    private static String loiVung;

    private record ApiCommand(Object quanLy, Method execute) {
        boolean chay(String lenh) throws IllegalAccessException, InvocationTargetException {
            return Boolean.TRUE.equals(execute.invoke(quanLy, lenh));
        }
    }

    private record BuildScope(Object quanLy, Object setting, Field giaTri, Method xoa, Method them,
                              ApiCommand apiCommand,
                              Object giaTriCu, Object[] selectionsCu) {
        void khoiPhuc() throws ReflectiveOperationException {
            try {
                xoa.invoke(quanLy);
                for (Object selection : selectionsCu) them.invoke(quanLy, selection);
            } finally {
                giaTri.set(setting, giaTriCu);
            }
        }
    }

    private CauBaritone() { }

    static boolean daCai() {
        return FabricLoader.getInstance().isModLoaded("baritone");
    }

    static boolean lenh(String lenh) {
        if (!daCai()) return false;
        if (buildScope != null) {
            try {
                return buildScope.apiCommand().chay(lenh);
            } catch (IllegalAccessException | InvocationTargetException | LinkageError e) {
                LOGGER.warn("Baritone API command failed while a restricted build was active: {}", lenh, e);
                return false;
            }
        }
        Object quanLy;
        Method chay;
        try {
            quanLy = goi("baritone.api.IBaritone", chinh(), "getCommandManager");
            chay = Class.forName("baritone.api.command.manager.ICommandManager").getMethod("execute", String.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            var player = MinecraftClient.getInstance().player;
            if (player == null) return false;
            player.networkHandler.sendChatMessage("#" + lenh);
            return true;
        }
        try {
            return Boolean.TRUE.equals(chay.invoke(quanLy, lenh));
        } catch (IllegalAccessException | InvocationTargetException e) {
            return false; // đã tới được API thì không gửi lại qua chat
        }
    }

    /** Keep the selection and restriction active until the builder has actually stopped. */
    static boolean xayTrongVung(int thietKe, List<TinhToan.Hop> vung) {
        if (!daCai()) return false;
        if (buildScope != null) {
            loiVung = "Baritone vẫn đang dùng vùng chọn của lần xây trước.";
            return false;
        }
        Object quanLy, muc, commandManager;
        ApiCommand apiCommand;
        Constructor<?> viTri;
        Method them, themCu, xoa;
        Field giaTri;
        try {
            Object baritone = chinh();
            quanLy = goi("baritone.api.IBaritone", baritone, "getSelectionManager");
            commandManager = goi("baritone.api.IBaritone", baritone, "getCommandManager");
            apiCommand = new ApiCommand(commandManager,
                    Class.forName("baritone.api.command.manager.ICommandManager").getMethod("execute", String.class));
            Class<?> kieu = Class.forName("baritone.api.selection.ISelectionManager");
            Class<?> khoi = Class.forName("baritone.api.utils.BetterBlockPos");
            viTri = khoi.getConstructor(int.class, int.class, int.class);
            them = kieu.getMethod("addSelection", khoi, khoi);
            themCu = kieu.getMethod("addSelection", Class.forName("baritone.api.selection.ISelection"));
            xoa = kieu.getMethod("removeAllSelections");
            Object ds = Class.forName("baritone.api.BaritoneAPI").getMethod("getSettings").invoke(null);
            muc = ds.getClass().getField("buildOnlySelection").get(ds);
            giaTri = muc.getClass().getField("value");
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            loiVung = "Bản Baritone này không hỗ trợ vùng chọn an toàn; hãy cài Baritone API tương thích.";
            LOGGER.warn("Cannot configure a restricted Baritone build", e);
            return false;
        }
        Object giaTriCu;
        Object[] selectionsCu;
        try {
            giaTriCu = giaTri.get(muc);
            selectionsCu = (Object[]) xoa.invoke(quanLy);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            loiVung = "Không thể đọc vùng chọn hiện tại của Baritone.";
            LOGGER.warn("Cannot save the current Baritone selection", e);
            return false;
        }
        BuildScope scope = new BuildScope(quanLy, muc, giaTri, xoa, themCu, apiCommand, giaTriCu, selectionsCu);
        try {
            for (var h : vung) {
                them.invoke(quanLy, viTri.newInstance(h.minX(), h.minY(), h.minZ()),
                        viTri.newInstance(h.maxX(), h.maxY(), h.maxZ()));
            }
            giaTri.set(muc, true);
            buildScope = scope;
            if (lenh("litematica " + thietKe)) {
                loiVung = null;
                return true;
            }
            loiVung = "Baritone từ chối lệnh xây trong vùng đã chọn.";
            giaiPhongVung();
            return false;
        } catch (ReflectiveOperationException | LinkageError | IllegalArgumentException e) {
            buildScope = scope;
            loiVung = "Không thể cấu hình vùng xây an toàn cho Baritone.";
            LOGGER.warn("Cannot configure the restricted Baritone selection", e);
            giaiPhongVung();
            return false;
        }
    }

    static String loiVung() {
        return loiVung;
    }

    static void giaiPhongVung() {
        BuildScope scope = buildScope;
        buildScope = null;
        if (scope == null) return;
        try {
            scope.khoiPhuc();
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.error("Failed to restore the prior Baritone selection and settings", e);
        }
    }

    /** null nếu không đọc được (bản standalone). */
    static Builder builder() {
        if (!daCai()) return null;
        try {
            Object b = goi("baritone.api.IBaritone", chinh(), "getBuilderProcess");
            String kieu = "baritone.api.process.IBuilderProcess";
            return new Builder((Boolean) goi(kieu, b, "isActive"), (Boolean) goi(kieu, b, "isPaused"));
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            return null;
        }
    }

    /** Giá trị cài đặt thật của Baritone; với bản standalone là giá trị mình gửi lần cuối (null = chưa biết). */
    static Boolean docCaiDat(String ten) {
        if (!daCai()) return null;
        try {
            Object ds = Class.forName("baritone.api.BaritoneAPI").getMethod("getSettings").invoke(null);
            Object muc = ds.getClass().getField(ten).get(ds);
            return (Boolean) muc.getClass().getField("value").get(muc);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            return daGui.get(ten);
        }
    }

    static void datCaiDat(String ten, boolean giaTri) {
        if (lenh("set " + ten + " " + giaTri)) daGui.put(ten, giaTri);
    }

    private static Object chinh() throws ReflectiveOperationException {
        Object provider = Class.forName("baritone.api.BaritoneAPI").getMethod("getProvider").invoke(null);
        return goi("baritone.api.IBaritoneProvider", provider, "getPrimaryBaritone");
    }

    private static Object goi(String kieu, Object doiTuong, String ten) throws ReflectiveOperationException {
        return Class.forName(kieu).getMethod(ten).invoke(doiTuong);
    }
}
