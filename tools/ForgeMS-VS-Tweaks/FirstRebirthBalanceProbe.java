import server.ForgeFirstRebirthBalance;
import server.ForgeRebirthAreaBalance;
import server.life.Monster;
import server.life.MonsterStats;
import constants.game.ExpTable;
import constants.game.GameConstants;

public final class FirstRebirthBalanceProbe {
    static int checks;
    static void check(boolean condition) {checks++;if(!condition)throw new AssertionError("Check "+checks);}
    public static void main(String[] args) {
        int[] ids={9400203,7140000,7160000,8190003,8190004};
        for(int id:ids) {
            for(int map=910000002;map<=910000006;map++) {
                var base=new MonsterStats();base.setHp(800);base.setExp(12345);
                var tuned=new Monster(id,base);
                var original=new Monster(id,base);
                ForgeRebirthAreaBalance.apply(map,tuned);
                check(tuned.getExp()==ForgeFirstRebirthBalance.experience(map,id,0));
                check(original.getExp()==12345&&base.getExp()==12345);
                check(tuned.getMaxHpLong()==800);
                int level=1,xp=0,kills=0;double mesos=0;
                while(level<200) {
                    int slot=level/20;
                    int low=ForgeFirstRebirthBalance.mesoMinimum(map,id,0);
                    int high=ForgeFirstRebirthBalance.mesoMaximum(map,id,0);
                    check(high>low);
                    mesos+=((low+high-1)/2.0)*250*GameConstants.getPlayerBonusMesoRate(slot)
                        *Math.min(1,400000.0*3*GameConstants.getPlayerBonusDropRate(slot)/999999);
                    xp+=tuned.getExp()*500*GameConstants.getPlayerBonusExpRate(slot);
                    kills++;
                    while(level<200&&xp>=ExpTable.getExpNeededForLevel(level))xp-=ExpTable.getExpNeededForLevel(level++);
                }
                double leaves=mesos/2_000_000_000;
                check(leaves>=1&&leaves<=2);
                check(kills>=1200&&kills<=2400);
                if(map==910000002)System.out.printf("mob=%d kills=%d minutes@1200/h=%.1f GL=%.3f%n",id,kills,kills/20.0,leaves);
            }
            for(int map:new int[]{50000,910000001,910000007,910000013,910000022,240040511}) {
                check(ForgeFirstRebirthBalance.experience(map,id,12345)==12345);
                check(ForgeFirstRebirthBalance.mesoMinimum(map,id,111)==111);
                check(ForgeFirstRebirthBalance.mesoMaximum(map,id,222)==222);
            }
        }
        check(ForgeFirstRebirthBalance.experience(910000002,100100,7)==7);
        check(config.YamlConfig.config.server.USE_ADD_RATES_BY_LEVEL);
        System.out.println("PASSED "+checks+" checks; level bonuses retained; candidate remains staged.");
        System.exit(0);
    }
}
