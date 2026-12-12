package server;
/** Pure 28-day per-character streak clock; open/preview never mutates the stored cycle. */
public record DailyCheckinState(int day,int mask,long lastClaim) {
 public static final long DAY=86_400_000L;
 public static final DailyCheckinState EMPTY=new DailyCheckinState(0,0,0);
 public DailyCheckinState {if(day<0||day>28||mask<0||(mask&~0x0FFFFFFF)!=0||lastClaim<0)throw new IllegalArgumentException("Invalid check-in state");}
 public int claimable(long now){if(lastClaim==0)return 1;long elapsed=now-lastClaim;if(elapsed<DAY)return 0;if(elapsed>=2*DAY||day>=28)return 1;return day+1;}
 public int viewDay(long now){int next=claimable(now);return next>0?next:day;}
 public int viewMask(long now){return claimable(now)==1?0:mask;}
 public long cooldownSeconds(long now){if(lastClaim==0)return 0;return Math.max(0,(DAY-(now-lastClaim)+999)/1000);}
 public DailyCheckinState claim(int requested,long now){if(requested<1||requested>28||requested!=claimable(now))throw new IllegalArgumentException("Day unavailable");return new DailyCheckinState(requested,viewMask(now)|(1<<(requested-1)),now);}
}
