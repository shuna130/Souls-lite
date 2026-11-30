import json, math, os
from PIL import Image, ImageDraw
R='src/main/resources/assets/souls/'
for d in ('textures/item','textures/gui','models/item','lang'):
    os.makedirs(R+d,exist_ok=True)
os.makedirs('src/main/resources/META-INF',exist_ok=True)

# (id, предмет, цвет RGB, русское имя, имя способности)
SOULS=[('determination','soul_red',(255,32,32)),('patience','soul_cyan',(66,252,255)),('bravery','soul_orange',(252,166,0)),
       ('integrity','soul_blue',(32,96,255)),('perseverance','soul_purple',(213,53,217)),('kindness','soul_green',(0,192,0)),
       ('justice','soul_yellow',(255,255,32))]
HEART=["................",
       "...XXXX..XXXX...",
       "..XXXXXXXXXXXX..",
       ".XXXXXXXXXXXXXX.",
       ".XXXXXXXXXXXXXX.",
       ".XXXXXXXXXXXXXX.",
       ".XXXXXXXXXXXXXX.",
       "..XXXXXXXXXXXX..",
       "...XXXXXXXXXX...",
       "....XXXXXXXX....",
       ".....XXXXXX.....",
       "......XXXX......",
       ".......XX.......",
       "................","................","................"]
def heart(color, fn=None):
    im=Image.new('RGBA',(16,16),(0,0,0,0)); px=im.load()
    for y,row in enumerate(HEART):
        for x,ch in enumerate(row):
            if ch!='X': continue
            c=fn(x,y) if fn else color
            r,g,b=c
            if (x,y) in ((3,2),(4,2),(3,3),(2,3)): r,g,b=[min(255,int(v+(255-v)*0.55)) for v in (r,g,b)]   # блик
            elif y>=9 or x>=12: r,g,b=[int(v*0.8) for v in (r,g,b)]                                      # тень
            px[x,y]=(r,g,b,255)
    return im

# предметы-души (пиксельное сердечко как в Undertale) и их иконки для интерфейса
for sid,item,col in SOULS:
    h=heart(col)
    h.save(R+f'textures/item/{item}.png'); h.save(R+f'textures/gui/soul_{sid}.png')
    json.dump({"parent":"minecraft:item/generated","textures":{"layer0":"souls:item/"+item}},open(R+f'models/item/{item}.json','w'))
# радужное сердце (все 7 душ)
def rainbow(x,y):
    cols=[c for _,_,c in SOULS]
    return cols[min(6,max(0,(y-1)*7//12))]
heart(None,rainbow).save(R+'textures/gui/soul_rainbow.png')
# заблокированная душа: серое сердце с замком
g=heart((70,70,78)); d=ImageDraw.Draw(g)
d.rectangle((6,7,9,10),fill=(190,190,200,255)); d.rectangle((7,5,8,6),outline=(190,190,200,255),fill=None); d.point((7,5),fill=(190,190,200,255)); d.point((8,5),fill=(190,190,200,255))
d.point((7,8),fill=(40,40,48,255)); d.point((7,9),fill=(40,40,48,255))
g.save(R+'textures/gui/soul_locked.png')

# иконки веток прокачки (белые, окрашиваются цветом души в интерфейсе)
S=128
def ico(name,fn):
    im=Image.new('RGBA',(S,S),(0,0,0,0)); d=ImageDraw.Draw(im); fn(d)
    im.resize((32,32),Image.LANCZOS).save(R+f'textures/gui/up_{name}.png')
W=(255,255,255,255)
def f_power(d):
    for k in range(8):
        a=k*math.pi/4; d.line([(64+math.cos(a)*16,64+math.sin(a)*16),(64+math.cos(a)*54,64+math.sin(a)*54)],fill=W,width=10)
    d.ellipse((46,46,82,82),fill=W)
def f_range(d):
    for r in (20,38,56): d.arc((64-r,64-r,64+r,64+r),200,340,fill=W,width=9)
    d.ellipse((56,76,72,92),fill=W)
def f_cd(d):
    d.polygon([(34,22),(94,22),(64,64),(94,106),(34,106),(64,64)],outline=W,fill=(255,255,255,70),width=8)
    d.polygon([(50,98),(78,98),(64,80)],fill=W)
ico('power',f_power); ico('range',f_range); ico('cd',f_cd)

# ================= тексты =================
N={'determination':('Решимость','Красная душа. Возвращает тебя и существ вокруг в состояние 10 секунд назад: здоровье, позиции и эффекты.'),
 'patience':('Терпение','Голубая душа. Замораживает всех мобов и снаряды в радиусе 20 блоков на 8 секунд.'),
 'bravery':('Храбрость','Оранжевая душа. Удар кулаком по земле: ударная волна, враги в радиусе 12 блоков разлетаются и получают огромный урон.'),
 'integrity':('Целостность','Синяя душа. Поднимает врагов в воздух, а затем с огромной силой вдавливает их в землю.'),
 'perseverance':('Настойчивость','Фиолетовая душа. Запирает выбранного врага в пространственной клетке на 10 секунд.'),
 'kindness':('Доброта','Зелёная душа. Огромный зелёный купол полностью защищает тебя и союзников от урона на 10 секунд.'),
 'justice':('Справедливость','Жёлтая душа. Огромный золотой луч пробивает всех врагов на своём пути.'),
 'rainbow':('Божественная форма','Радужная способность всех 7 душ. 15 секунд неуязвимости, враги в радиусе 30 блоков поднимаются в воздух, над тобой растёт радужная сфера и взрывается колоссальной волной. После этого все души теряют силу на 2 минуты.')}
lang={"itemGroup.souls":"Души (Undertale)","key.categories.souls":"Undertale Souls Controls",
 "key.souls.wheel":"Колесо душ","key.souls.use":"Использовать выбранную способность","key.souls.upgrade":"Прокачка душ"}
for i in range(8): lang[f"key.souls.skill{i+1}"]=f"Способность души {i+1}"
for sid,item,col in SOULS: lang[f"item.souls.{item}"]="Душа: "+N[sid][0]
for sid,(n,ds) in N.items():
    lang[f"soul.souls.{sid}.name"]=n; lang[f"soul.souls.{sid}.desc"]=ds
lang.update({
 "message.souls.got":"Ты поглотил душу: %s","message.souls.dup":"Эта душа уже у тебя: +2 очка прокачки","message.souls.rainbow":"Все семь душ собраны! Открыта Божественная форма",
 "message.souls.locked":"Эта душа ещё не поглощена","message.souls.cooldown":"Перезарядка: %s с","message.souls.lock":"Души без сил ещё %s с",
 "message.souls.notarget":"Нет цели","message.souls.nohistory":"Пока нечего перематывать, подожди несколько секунд",
 "message.souls.point":"+1 очко прокачки душ","message.souls.upgraded":"Улучшено: %s","message.souls.nopoints":"Недостаточно очков",
 "souls.wheel.locked":"Заблокировано: поглоти душу","souls.wheel.cooldown":"Перезарядка: %s с","souls.wheel.select":"ЛКМ — выбрать","souls.wheel.lockrem":"Души без сил: %s с",
 "souls.up.title":"Прокачка душ","souls.up.points":"Очки: %s","souls.up.kills":"Убито мобов: %s (каждые 20 — очко)","souls.up.max":"МАКС","souls.up.cost":"Цена: %s","souls.up.click":"ЛКМ — улучшить",
 "souls.up.power":"Сила","souls.up.range":"Радиус","souls.up.cd":"Перезарядка",
 "souls.up.power.desc":"Урон и мощность способности","souls.up.range.desc":"Радиус, дальность","souls.up.cd.desc":"Время перезарядки",
 "souls.up.locked":"Душа не поглощена",
 "commands.souls.done":"Готово: затронуто игроков — %s","commands.souls.unknown":"Неизвестная душа: %s","commands.souls.points":"Очки прокачки душ: %s"})
for l in ('ru_ru','en_us'): json.dump(lang,open(R+f'lang/{l}.json','w'),ensure_ascii=False,indent=1)
json.dump({"pack":{"description":"Undertale Souls","pack_format":15}},open('src/main/resources/pack.mcmeta','w'))
open('src/main/resources/META-INF/mods.toml','w',encoding='utf-8').write("""modLoader="javafml"
loaderVersion="[47,)"
license="All Rights Reserved"

[[mods]]
modId="souls"
version="1.0.0"
displayName="Undertale Souls"
description='''
Семь душ Undertale падают с мобов с шансом 1%. Поглоти душу, получи способность, прокачивай её и собери все семь.
'''

[[dependencies.souls]]
modId="forge"
mandatory=true
versionRange="[47,)"
ordering="NONE"
side="BOTH"

[[dependencies.souls]]
modId="minecraft"
mandatory=true
versionRange="[1.20.1,1.21)"
ordering="NONE"
side="BOTH"
""")
open('gradle.properties','w').write("""org.gradle.jvmargs=-Xmx3G
org.gradle.daemon=false
minecraft_version=1.20.1
minecraft_version_range=[1.20.1,1.21)
forge_version=47.3.0
forge_version_range=[47,)
loader_version_range=[47,)
mapping_channel=official
mapping_version=1.20.1
mod_id=souls
mod_name=Undertale Souls
mod_license=All Rights Reserved
mod_version=1.0.0
mod_group_id=dev.souls
mod_authors=you
mod_description=Souls
""")
