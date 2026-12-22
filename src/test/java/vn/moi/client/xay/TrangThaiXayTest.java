package vn.moi.client.xay;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrangThaiXayTest {
    @Test
    void supportsStartPauseResumeAndStopTransitions() {
        var state = TrangThaiXay.TrangThai.TAT;
        state = TrangThaiXay.chuyen(state, TrangThaiXay.Lenh.BAT_DAU);
        assertEquals(TrangThaiXay.TrangThai.DANG_XAY, state);

        state = TrangThaiXay.chuyen(state, TrangThaiXay.Lenh.TAM_DUNG);
        assertEquals(TrangThaiXay.TrangThai.TAM_DUNG, state);

        state = TrangThaiXay.chuyen(state, TrangThaiXay.Lenh.TIEP_TUC);
        assertEquals(TrangThaiXay.TrangThai.DANG_XAY, state);

        assertEquals(TrangThaiXay.TrangThai.TAT,
                TrangThaiXay.chuyen(state, TrangThaiXay.Lenh.DUNG));
    }

    @Test
    void rejectsTransitionsThatDoNotApplyToCurrentState() {
        assertEquals(TrangThaiXay.TrangThai.TAT,
                TrangThaiXay.chuyen(TrangThaiXay.TrangThai.TAT, TrangThaiXay.Lenh.TAM_DUNG));
        assertEquals(TrangThaiXay.TrangThai.TAM_DUNG,
                TrangThaiXay.chuyen(TrangThaiXay.TrangThai.TAM_DUNG, TrangThaiXay.Lenh.BAT_DAU));
    }
}
