import com.pmdeveloper.fastpulse.FastCore;
import com.pmdeveloper.fastpulse.FastExcelExporter;
import com.pmdeveloper.fastpulse.FastModels.FastPlan;
import com.pmdeveloper.fastpulse.FastModels.FastSession;
import com.pmdeveloper.fastpulse.FastModels.MetabolicStage;
import com.pmdeveloper.fastpulse.FastModels.WeightLog;

import java.util.Collections;
import java.util.List;

public class HostFastLogicTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) throws Exception {
        long t0 = 1_700_000_000_000L;
        long h13 = t0 + 13L * 3600_000L + 15L * 60_000L;

        // 1. Timer elapsed & remaining
        check(FastCore.elapsedMs(t0, h13) == 13L * 3600_000L + 15L * 60_000L, "elapsed ms");
        check("13:15:00".equals(FastCore.formatHms(FastCore.elapsedMs(t0, h13))), "HMS format");
        check(FastCore.remainingMs(t0, 16, h13) == 2L * 3600_000L + 45L * 60_000L, "remaining 16:8");

        // 2. Metabolic stages progression
        check(FastCore.stageForHours(1.5) == MetabolicStage.FED, "fed stage");
        check(FastCore.stageForHours(13.25) == MetabolicStage.FAT_BURN, "fat burn stage");
        check(FastCore.stageForHours(17.0) == MetabolicStage.KETOSIS, "ketosis stage");
        check(FastCore.stageForHours(24.5) == MetabolicStage.AUTOPHAGY, "autophagy stage");

        // 3. Water progress clamping
        check(Math.abs(FastCore.waterProgress(1100, 2200) - 0.5f) < 1e-4, "50% water");
        check(Math.abs(FastCore.waterProgress(3000, 2200) - 1.0f) < 1e-4, "water clamped 1.0");

        // 4. Plan codes & .xlsx binary export
        List<FastSession> hist = Collections.singletonList(new FastSession(t0, t0 + 16L * 3600_000L, 16, true));
        List<WeightLog> wlogs = Collections.singletonList(new WeightLog("2026-12-07", 68.5));
        check(FastCore.countCompletedFasts(hist) == 1, "completed fast count");
        byte[] xlsx = FastExcelExporter.buildXlsxBytes(hist, wlogs, true);
        check(xlsx.length > 500 && xlsx[0] == 'P' && xlsx[1] == 'K', "XLSX ZIP header OK");
        check(FastPlan.values().length == 5, "5 plans");

        System.out.println("HostFastLogicTest: ALL 4 TESTS PASSED");
    }
}
