"""Read-only progression model; measurements are assumptions, not a playtest."""
from pathlib import Path
import re, json, xml.etree.ElementTree as ET

root = Path(r'C:\C_Dev_maple_NEW\Cosmic')
source = (root/'src/main/java/constants/game/ExpTable.java').read_text()
requirements = [int(x) for x in re.search(r'int\[\] exp = \{([^}]+)', source)[1].split(',')]
bonus = [1,2,3,5,8,13,21,34,55,89,144,233,377,610]
meso_bonus = [1,3,6,10,15,21,28,36,45,55,66,78,91,105]
drop_bonus = list(range(1,15))
native = {9400203:(112,165),7140000:(361,540),7160000:(400,600),8190003:(697,1020),8190004:(750,1150)}

def run(mob_exp, meso_range, scaled):
    level, xp, kills, mesos = 1, 0, 0, 0
    while level < 200:
        slot = level//20
        xp += min(2147483647, mob_exp*500*(bonus[slot] if scaled else 1))
        chance = min(1,400000*3*(drop_bonus[slot] if scaled else 1)/999999)
        mesos += ((sum(meso_range)-1)/2)*250*(meso_bonus[slot] if scaled else 1)*chance
        kills += 1
        while level < 200 and xp >= requirements[level]:
            xp -= requirements[level]
            level += 1
    return {'kills':kills, 'goldLeavesAtFullPickup':round(mesos/2_000_000_000,3),
            'minutesAt1200KillsPerHour':round(kills/20,1)}

rows=[]
proposed={9400203:(500,(100,180)),7140000:(550,(110,200)),
          7160000:(600,(120,220)),8190003:(700,(140,250)),8190004:(750,(150,270))}
for mob_id,meso_range in native.items():
    info=ET.parse(root/f'wz/Mob.wz/{mob_id:07}.img.xml').getroot().find("imgdir[@name='info']")
    values={n.get('name'):n.get('value') for n in info}
    rows.append({'mob':mob_id,'hp':int(values['maxHP']),'baseExp':int(values['exp']),
        'currentLevelBonuses':run(int(values['exp']),meso_range,True),
        'flatRates':run(int(values['exp']),meso_range,False),
        'candidateKeepingLevelBonuses':run(*proposed[mob_id],True)})
report={'requiredExpLevel1To200':sum(requirements[1:200]),'worldRates':{'exp':500,'meso':250,'drop':3},
        'target':{'firstRebirthMinutes':[60,120],'goldLeaves':[1,2],'mesosPerGoldLeaf':2000000000},
        'assumptions':['Solo, no buffs/coupons/events; each row farms one species from level 1 to 200.',
                       'Timing assumes 1,200 kills/hour; this must be measured in fresh-character playtests.',
                       'All meso bags collected; purchase costs and starter quest income excluded.'],
        'mobs':rows}
Path('.ioc-pass/first-rebirth-model.json').write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps(report,indent=2))
