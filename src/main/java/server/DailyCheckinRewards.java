package server;
/** Owner-approved test table. Keep actual economy rewards separate until balancing is agreed. */
public final class DailyCheckinRewards {
 public static final int CYCLE_DAYS=28,MIN_LEVEL=10;
 private DailyCheckinRewards(){}
 public static int iconItemId(int day){if(day<1||day>28)throw new IllegalArgumentException("Day");return 2000000;}
 public static String tooltip(int day){if(day<1||day>28)throw new IllegalArgumentException("Day");return "Day "+day+"\n- 1 meso (test reward)";}
}
