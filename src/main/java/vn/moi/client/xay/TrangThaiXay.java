package vn.moi.client.xay;

/** Pure state transitions for an automatic build session. */
final class TrangThaiXay {
    enum TrangThai { TAT, DANG_XAY, TAM_DUNG }
    enum Lenh { BAT_DAU, TAM_DUNG, TIEP_TUC, DUNG }

    private TrangThaiXay() { }

    static TrangThai chuyen(TrangThai hienTai, Lenh lenh) {
        return switch (lenh) {
            case BAT_DAU -> hienTai == TrangThai.TAT ? TrangThai.DANG_XAY : hienTai;
            case TAM_DUNG -> hienTai == TrangThai.DANG_XAY ? TrangThai.TAM_DUNG : hienTai;
            case TIEP_TUC -> hienTai == TrangThai.TAM_DUNG ? TrangThai.DANG_XAY : hienTai;
            case DUNG -> TrangThai.TAT;
        };
    }
}
