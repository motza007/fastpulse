package com.pmdeveloper.fastpulse;

import java.util.UUID;

/**
 * Pure-Java domain models for FastPulse zero-account intermittent fasting & hydration.
 */
public final class FastModels {

    public enum FastPlan {
        LEAN_14_10("14:10", 14, "Gentle 14:10", "เริ่มต้น 14:10"),
        CLASSIC_16_8("16:8", 16, "Classic 16:8", "มาตรฐาน 16:8"),
        WARRIOR_18_6("18:6", 18, "Deep 18:6", "เข้มข้น 18:6"),
        DEEP_20_4("20:4", 20, "Warrior 20:4", "นักรบ 20:4"),
        OMAD_23_1("23:1", 23, "OMAD 23:1", "วันละมื้อ 23:1");

        public final String code;
        public final int goalHours;
        public final String labelEn;
        public final String labelTh;

        FastPlan(String code, int goalHours, String labelEn, String labelTh) {
            this.code = code;
            this.goalHours = goalHours;
            this.labelEn = labelEn;
            this.labelTh = labelTh;
        }
    }

    public enum MetabolicStage {
        FED(0, "Blood Sugar Rising", "ย่อยอาหารและอินซูลิน"),
        POST_ABSORPTIVE(4, "Sugar Stabilizing", "ระดับน้ำตาลเริ่มนิ่ง"),
        FAT_BURN(12, "Fat Burning Zone", "โหมดเผาผลาญไขมัน"),
        KETOSIS(16, "Ketosis Activated", "เข้าสู่คีโตซิสเต็มขั้น"),
        AUTOPHAGY(24, "Autophagy & Renewal", "เซลล์ฟื้นฟูระดับลึก");

        public final int startHour;
        public final String titleEn;
        public final String titleTh;

        MetabolicStage(int startHour, String titleEn, String titleTh) {
            this.startHour = startHour;
            this.titleEn = titleEn;
            this.titleTh = titleTh;
        }
    }

    public static final class FastSession {
        public String id;
        public long startMs;
        public long endMs;
        public int goalHours;
        public boolean completed;

        public FastSession(long startMs, long endMs, int goalHours, boolean completed) {
            this.id = UUID.randomUUID().toString();
            this.startMs = startMs;
            this.endMs = endMs;
            this.goalHours = Math.max(1, goalHours);
            this.completed = completed;
        }
    }

    public static final class WeightLog {
        public String dateKey;
        public double kg;

        public WeightLog(String dateKey, double kg) {
            this.dateKey = dateKey;
            this.kg = Math.max(20.0, Math.min(350.0, kg));
        }
    }

    private FastModels() {}
}
