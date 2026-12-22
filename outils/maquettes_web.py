"""Maquettes de la version web de Mairie Poppins (téléphone 412 x 915 et ordinateur 1280 x 1010, clair et sombre).

Une page web se dessine mieux en page web : ces maquettes sont du HTML, photographié par Chromium (Playwright). Les
icônes viennent de outils/maquettes.py, la police Outfit du kit graphisme. Données inventées.
À lancer depuis la racine du dépôt :
    python3 outils/maquettes_web.py    -> docs/maquettes/104-… à 107-…, en PNG
"""
import json, os, re, subprocess, tempfile

R = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
OUT = os.path.join(R, "docs", "maquettes")

src=open(R+"/outils/maquettes.py", encoding="utf-8").read()
MP=re.search(r"^MP = \((.*?)\)\n\n",src,re.S|re.M).group(1); MP="".join(re.findall(r"'([^']*)'",MP))
F=R+"/kit-graphisme-app/kit-base/src/main/res/font"
P={ # icones au trait
"gear":'<circle cx="12" cy="12" r="3.2"/><path d="M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M5.5 18.5l1.7-1.7M16.8 7.2l1.7-1.7"/><circle cx="12" cy="12" r="6.6"/>',
"chev":'<path d="M9 6l6 6-6 6"/>',"ext":'<path d="M9 6h9v9M18 6L7 17"/>',"search":'<circle cx="11" cy="11" r="6.5"/><path d="M16 16l4.5 4.5"/>',
"check":'<path d="M5 12.5l4.5 4.5L19 7.5"/>',"tri":'<path d="M12 4L3 20h18zM12 10v5M12 17.4v.2"/>',
"mairie":'<path d="M4 20h16M5.5 20v-8M18.500 20v-8M9 20v-5M12 20v-5M15 20v-5M3.500 12h17L12 7zM12 7V3h3.500"/>',
"mont":'<path d="M3 18l6-9 4 5.500 2-2.500 6 6z"/>',"feu":'<path d="M12 3c1 3.500 5.500 5.500 5.500 10.500a5.500 5.500 0 0 1-11 0c0-2 1-3.500 2-4.500.5 1.500 1.200 2 2 2C10.500 8 10.500 5.500 12 3z"/>',
"orage":'<path d="M7 16a4 4 0 0 1 0-8 5 5 0 0 1 9.500 0A4 4 0 0 1 17 16M12.500 11l-2.500 4h4l-2.500 4"/>',
"fil":'<path d="M4 7h16M4 12h16M4 17h10"/>',"agenda":'<rect x="4" y="5.500" width="16" height="14.500" rx="2"/><path d="M4 10h16M8.500 3.500v4M15.500 3.500v4"/>',
"tel":'<rect x="7" y="3" width="10" height="18" rx="2"/><path d="M11 18h2"/>'}
def _c(n):
    m=re.search(r"^"+n+r" = \(?((?:\s*'[^']*'\s*)+)",src,re.M); return "".join(re.findall(r"'([^']*)'",m.group(1)))
P.update(mairie=_c("MAIRIE"),mont=_c("MONTAGNE"),ext=_c("EXTERNE"),orage=_c("NUAGE"),tri=_c("ALERTE"))
def i(n,s=24,c=""): return f'<svg class="i {c}" width="{s}" height="{s}" viewBox="0 0 24 24">{P[n]}</svg>'
logo=lambda s:f'<svg class="i logo" width="{s}" height="{s}" viewBox="0 0 48 48">{MP}</svg>'
CSS=f"""@font-face{{font-family:Outfit;font-weight:300;src:url(file://{F}/kit_outfit_light.ttf)}}@font-face{{font-family:Outfit;font-weight:700;src:url(file://{F}/kit_outfit_bold.ttf)}}
*{{box-sizing:border-box;margin:0}}
.clair{{--bg:#fff;--card:#F3F3F3;--text:#14181A;--muted:#566064;--faded:#8A9397;--line:#DFE3E1;--accent:#6750A4;--on:#fff;--soft:#EDE7F6;--st:#4F378B;--or:#E8590C;--ja:#D9A400}}
.sombre{{--bg:#000;--card:#161616;--text:#ECEFEE;--muted:#A3ADB0;--faded:#6F7A7E;--line:#2A3134;--accent:#D0BCFF;--on:#21005D;--soft:#2B2340;--st:#E0D2FF;--or:#FF7B00;--ja:#FFD600}}
body{{font:400 15px/1.35 Roboto,Arial,sans-serif;background:var(--bg);color:var(--text);overflow:hidden}}
.i{{fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round;flex:none;display:block}} .logo{{stroke-width:1.2}}
.r{{display:flex;align-items:center}} .g{{flex:1;min-width:0}} .m{{color:var(--muted);font-size:13px}} .f{{color:var(--faded)}} .a{{color:var(--accent)}}
.nom{{font:300 25px Outfit;color:var(--muted);letter-spacing:-.2px}} .nom b{{font-weight:700;color:var(--accent)}}
.rond{{width:44px;height:44px;border-radius:22px;background:var(--card);display:grid;place-items:center}}
.barre{{height:60px;padding:10px 16px;display:flex;align-items:center}} .barre div{{flex:1;height:38px;border-radius:19px;background:var(--card);color:var(--muted);font-size:13px;display:grid;place-items:center}}
.puces{{display:flex;gap:8px;margin:14px 0 16px}} .puce{{height:36px;border:1px solid var(--faded);border-radius:10px;padding:0 14px 0 10px;display:flex;gap:6px;align-items:center;font-size:14px;white-space:nowrap}} .puce.on{{background:var(--soft);border-color:var(--soft);color:var(--st)}}
.carte{{background:var(--card);border-radius:16px;padding:16px;margin-bottom:12px}} .carte.or{{border:2px solid var(--or);padding:14px}}
.al{{gap:12px;padding:10px 0;border-top:1px solid var(--line)}} .al.p{{border:0}} .ro{{width:34px;height:34px;border-radius:17px;border:2.5px solid;display:grid;place-items:center}} .ro .i{{color:var(--text)}}
.src{{width:36px;height:36px;border-radius:18px;background:var(--soft);color:var(--st);display:grid;place-items:center;margin-right:10px}} .src.n{{background:none;border:1px solid var(--faded);color:var(--text)}}
.pas{{background:var(--soft);color:var(--st);font-size:12px;border-radius:12px;padding:4px 11px}} h3{{font-size:16.5px;font-weight:500;margin:10px 0 4px}} .txt{{color:var(--muted);font-size:14px}}
.lien{{color:var(--accent);font-size:13.5px;margin-top:10px;gap:4px}}
.sec{{font-size:13px;color:var(--muted);margin:16px 10px 8px;font-weight:500}} .ev{{gap:14px;padding:10px 0;border-top:1px solid var(--line)}} .ev.p{{border:0}} .pave{{width:44px;height:48px;border-radius:10px;background:var(--soft);color:var(--st);text-align:center;font-size:11.5px;padding-top:5px;line-height:1.3}} .pave b{{display:block;font-size:17px}}
.ong{{position:absolute;left:0;right:0;bottom:0;height:92px;background:var(--card);display:flex;justify-content:space-around;padding:10px 50px 0;font-size:12.5px;text-align:center}} .ong .i{{margin:0 auto}} .ong span{{display:block;width:64px;padding:4px 0;border-radius:16px;margin-bottom:4px}} .ong .on{{font-weight:600}} .ong .on span{{background:var(--soft);color:var(--st)}}
.bouton{{background:var(--accent);color:var(--on);height:56px;border-radius:16px;display:grid;place-items:center;font-size:16px;font-weight:500}} .ch{{height:48px;border-radius:24px;background:var(--card);color:var(--muted);gap:12px;padding:0 18px}}
.co{{height:50px;border-top:1px solid var(--line);font-size:16px}} .co.p{{border:0}} .pied{{text-align:center;color:var(--muted);font-size:12.5px;line-height:1.6;padding:6px}}
"""
def al(p,ic,col,t,s): return f'<div class="r al {p}"><div class="ro" style="border-color:var(--{col})">{i(ic,20)}</div><div class=g>{t}<div class=m>{s}</div></div>{i("ext",18,"f")}</div>'
alertes='<div class="carte or"><div class=r style="margin-bottom:4px"><b class=g style="font-size:13.5px">Alertes en cours</b><span class=m>mis à jour à 11 h 50</span></div>'+al("p","orage","or","Vigilance orange vent","Aujourd\'hui · Météo-France")+al("","orage","ja","Vigilance jaune neige","Demain · Météo-France")+'</div>'
def an(src,d,t,x,site,mairie=True,n=False): return f'<div class=carte><div class=r><div class="src {"" if mairie else "n"}">{i("mairie" if mairie else "mont",21)}</div><div class=g style="font-size:14px">{src}<div class=m>{d}</div></div>{"<span class=pas>Nouveau</span>" if n else ""}</div><h3>{t}</h3><div class=txt>{x}</div><div class="r lien">Lire sur {site} {i("ext",16)}</div></div>'
A=[an("Mairie de Fillols","Aujourd\'hui","Coupure d\'eau mercredi 23 décembre, de 9 h à 12 h","Travaux sur le réseau, route du Col. Pensez à faire des réserves.","www.fillols.fr",n=True),
an("CC Conflent Canigó","Hier","Médiathèque fermée pendant les fêtes","Réouverture le mardi 5 janvier aux horaires habituels.","www.conflentcanigo.fr",False,True),
an("Mairie de Catllar","18 déc.","Collecte des sapins après les fêtes","Un point de dépôt sera ouvert près des ateliers municipaux.","catllar.fr")]
def ev(p,j,mo,t,s): return f'<div class="r ev {p}"><div class=pave><b>{j}</b>{mo}</div><div class=g>{t}<div class=m>{s}</div></div>{i("ext",18,"f")}</div>'
def sec(t,*e): return f'<div class=sec>{t}</div><div class=carte style="padding:4px 16px">{"".join(e)}</div>'
s1=sec("Cette semaine",ev("p",26,"déc.","Rifla del curs de català","Samedi · Fillols"),ev("",27,"déc.","Concert de Noël","Dimanche 17 h · église, Catllar"))
s2=sec("La semaine prochaine",ev("p",31,"déc.","Marché de fin d\'année","Jeudi · Catllar"))
s3=sec("Plus tard",ev("p",9,"janv.","Vœux de l\'équipe municipale","Samedi · Fillols"),ev("",20,"janv.","Conseil municipal","Mercredi · Fillols"))
barre='<div class=barre><div>auborddulit.github.io</div></div>'
tete=f'<div class=r>{logo(40)}<div class="nom g" style="margin-left:10px">Mairie <b>Poppins</b></div><div class=rond>{i("gear")}</div></div>'
puces=f'<div class=puces><div class="puce on">{i("check",18)}Tout</div><div class=puce>{i("tri",18)}Alertes</div><div class=puce>{i("mairie",18)}Fillols</div><div class=puce>{i("mairie",18)}Catllar</div></div>'
ong=lambda k:'<div class=ong>'+"".join(f'<div class="{"on" if n==k else ""}"><span>{i(n)}</span>{t}</div>' for n,t in [("fil","Fil"),("agenda","Agenda")])+'</div>'
appli=f'<div class="carte r" style="gap:12px">{i("tel")}<div class=g style="font-size:14px">Sur Android, l\'appli te prévient<div class=m>Le site, lui, n\'envoie pas de notifications.</div></div>{i("chev",22,"f")}</div>'
pied='<div class=pied>Mis à jour aujourd\'hui à 11 h 50<br>Site non officiel : la source fait foi.</div>'
def tel(c): return barre+f'<div style="padding:6px 16px">{c}</div>'
villes=["Arboussols","Baillestavy","Campôme","Catllar","Codalet","Corneilla-de-Conflent","Fillols"]
commune=f'<div style="text-align:center;padding-top:14px">{logo(52).replace("i logo","i logo c")}<div style="font-size:25px;margin:10px 0 6px">Ta commune ?</div><div class=txt style="padding:0 18px 16px">Les annonces de ta mairie, de la CC Conflent Canigó et les alertes, au même endroit. Tu peux choisir plusieurs communes.</div></div><div class="r ch">{i("search",22)}Chercher une commune</div><div class=carte style="padding:2px 16px;margin:16px 0">'+"".join(f'<div class="r co {"p" if n==0 else ""}"><span class=g>{v}</span>{i("check",24,"a") if v in("Catllar","Fillols") else ""}</div>' for n,v in enumerate(villes))+'</div><div style="text-align:center;font-size:13.5px;margin-bottom:12px">Choisies : Catllar, Fillols</div><div class=bouton>Voir les annonces</div><div class=pied style="padding-top:12px">Ton choix reste dans ce navigateur. Sans compte.<br>Site non officiel : la source fait foi.</div>'
ordi=f'<div style="max-width:1080px;margin:0 auto;padding:26px 0"><div class=r>{logo(46)}<div class="nom g" style="margin-left:12px;font-size:29px">Mairie <b>Poppins</b></div><div class="puce" style="height:42px;border-radius:21px;padding:0 18px 0 14px">{i("gear",20)}Tes communes</div></div><div style="margin:8px 0 4px">{puces}</div><div style="display:grid;grid-template-columns:1fr 400px;gap:28px;align-items:start"><div>{"".join(A)}</div><div>{alertes}<div style="font-size:20px;margin:22px 0 -4px 4px">Agenda</div>{s1}{s2}{s3}{appli}</div></div>{pied}</div>'
pages={"104-web-commune":(412,915,tel(commune)),"105-web-fil":(412,915,tel(tete+puces+alertes+"".join(A))+ong("fil")),"106-web-agenda":(412,915,tel('<div class=r><div class=g style="font-size:26px">Agenda</div><div class=rond>'+i("gear")+'</div></div><div class=m style="margin-top:6px">Les événements de tes communes, par date.</div>'+s1+s2+s3)+ong("agenda")),"107-web-ordinateur":(1280,1010,ordi)}

PHOTO = """
const { chromium } = require('playwright');
(async () => {
  const [dossier, sortie, liste] = process.argv.slice(1);
  const b = await chromium.launch();
  const p = await (await b.newContext({ deviceScaleFactor: 2 })).newPage();
  for (const [nom, w, h] of JSON.parse(liste)) {
    await p.setViewportSize({ width: w, height: h });
    await p.goto(`file://${dossier}/${nom}.html`);
    await p.evaluate(() => document.fonts.ready);
    await p.screenshot({ path: `${sortie}/${nom}.png` });
  }
  await b.close();
})();
"""


def main():
    with tempfile.TemporaryDirectory() as d:
        liste = []
        for nom, (w, h, contenu) in pages.items():
            for th in ("clair", "sombre"):
                with open(f"{d}/{nom}-{th}.html", "w", encoding="utf-8") as f:
                    f.write(f'<!doctype html><meta charset=utf-8><style>{CSS} .c{{margin:0 auto}}</style>'
                            f'<body class={th} style="width:{w}px;height:{h}px;position:relative">{contenu}')
                liste.append([f"{nom}-{th}", w, h])
        subprocess.run(["node", "-e", PHOTO, d, OUT, json.dumps(liste)], check=True)
    print("ok")


if __name__ == "__main__":
    main()
