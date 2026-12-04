"""Renders UI previews of Jot Notes from the app's real design values (colours, fonts, spacing, icons)."""
import subprocess, os, sys

ICONS = {
 'back':"M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z",
 'share':"M18,16.08c-0.76,0 -1.44,0.3 -1.96,0.77L8.91,12.7c0.05,-0.23 0.09,-0.46 0.09,-0.7s-0.04,-0.47 -0.09,-0.7l7.05,-4.11c0.54,0.5 1.25,0.81 2.04,0.81 1.66,0 3,-1.34 3,-3s-1.34,-3 -3,-3 -3,1.34 -3,3c0,0.24 0.04,0.47 0.09,0.7L8.04,9.81C7.5,9.31 6.79,9 6,9c-1.66,0 -3,1.34 -3,3s1.34,3 3,3c0.79,0 1.5,-0.31 2.04,-0.81l7.12,4.16c-0.05,0.21 -0.08,0.43 -0.08,0.65 0,1.61 1.31,2.92 2.92,2.92 1.61,0 2.92,-1.31 2.92,-2.92s-1.31,-2.92 -2.92,-2.92z",
 'delete':"M6,19c0,1.1 0.9,2 2,2h8c1.1,0 2,-0.9 2,-2V7H6v12zM19,4h-3.5l-1,-1h-5l-1,1H5v2h14V4z",
 'add':"M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z",
 'clock':"M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM12.5,7H11v6l5.25,3.15 0.75,-1.23 -4.5,-2.67z",
 'pin':"M16,9V4l1,0c0.55,0 1,-0.45 1,-1v0c0,-0.55 -0.45,-1 -1,-1H7C6.45,2 6,2.45 6,3v0c0,0.55 0.45,1 1,1l1,0v5c0,1.66 -1.34,3 -3,3h0v2h5.97v7l1,1l1,-1v-7H19v-2h0C17.34,12 16,10.66 16,9z",
 'send':"M2.01,21L23,12 2.01,3 2,10l15,2 -15,2z",
 'search':"M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5 16,5.91 13.09,3 9.5,3S3,5.91 3,9.5 5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z",
 'close':"M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z",
 'text':"M2.5,4v3h5v12h3V7h5V4H2.5zM21.5,9h-9v3h3v7h3v-7h3V9z",
 'open':"M19,19H5V5h7V3H5c-1.11,0 -2,0.9 -2,2v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2v-7h-2v7zM14,3v2h3.59l-9.83,9.83 1.41,1.41L19,6.41V10h2V3h-7z",
 'mic':"M12,14c1.66,0 2.99,-1.34 2.99,-3L15,5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.48 6,-3.3 6,-6.72h-1.7z",
 'cbon':"M19,3H5c-1.11,0 -2,0.9 -2,2v14c0,1.1 0.89,2 2,2h14c1.11,0 2,-0.9 2,-2V5c0,-1.1 -0.89,-2 -2,-2zM10,17l-5,-5 1.41,-1.41L10,14.17l7.59,-7.59L19,8l-9,9z",
 'cboff':"M19,5v14H5V5h14m0,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2z",
 'signal':"M2,22h20V2z", 'batt':"M15.67,4H14V2h-4v2H8.33C7.6,4 7,4.6 7,5.33v15.33C7,21.4 7.6,22 8.33,22h7.33c0.74,0 1.34,-0.6 1.34,-1.33V5.33C17,4.6 16.4,4 15.67,4z",
 'wifi':"M1,9l2,2c4.97,-4.97 13.03,-4.97 18,0l2,-2C16.93,2.93 7.08,2.93 1,9zM9,17l3,3 3,-3c-1.65,-1.66 -4.34,-1.66 -6,0zM5,13l2,2c2.76,-2.76 7.24,-2.76 10,0l2,-2C15.14,9.14 8.87,9.14 5,13z",
}

def ic(name, color, size=24, extra=''):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" style="flex:none;{extra}"><path fill="{color}" d="{ICONS[name]}"/></svg>'

LIGHT = dict(bg='#F6F4EF', surface='#FFFFFF', alt='#EFECE5', border='#E3DFD6', text='#1B1B1F', dim='#5E5A66',
             accent='#2F6F5E', onacc='#FFFFFF', note='#3366A8', check='#2E7D4F', link='#7B4BB7', code='#A85A12', voice='#B23A62', scrim='rgba(0,0,0,.32)', dialog='#FAFAF8')
DARK = dict(bg='#121314', surface='#1D1E20', alt='#26282B', border='#303235', text='#ECEBE7', dim='#A9A6AE',
            accent='#7CC4AE', onacc='#0D1F1A', note='#8DB4EA', check='#84CF9F', link='#C3A3EE', code='#E7AE6E', voice='#F29BB8', scrim='rgba(0,0,0,.55)', dialog='#232427')

def css(c):
    return f"""
@font-face{{font-family:R;src:url(fonts/reading_regular.ttf)}}
@font-face{{font-family:R;font-weight:700;src:url(fonts/reading_bold.ttf)}}
@font-face{{font-family:M;src:url(fonts/mono_regular.ttf)}}
@font-face{{font-family:T;src:url(fonts/telugu.woff2)}}
@font-face{{font-family:T;font-weight:700;src:url(fonts/telugu-b.woff2)}}
@font-face{{font-family:D;src:url(fonts/deva.woff2)}}
@font-face{{font-family:D;font-weight:700;src:url(fonts/deva-b.woff2)}}
*{{box-sizing:border-box;margin:0;padding:0}}
html,body{{width:412px;height:892px;overflow:hidden}}
body{{background:{c['bg']};color:{c['text']};font-family:R,T,D,'Noto Sans CJK SC',sans-serif;line-height:1.22;position:relative;-webkit-font-smoothing:antialiased}}
.status{{height:30px;display:flex;align-items:center;padding:0 22px;font-size:14px;font-weight:700;justify-content:space-between}}
.status .r{{display:flex;gap:6px;align-items:center}}
.row{{display:flex;align-items:center}}
.dim{{color:{c['dim']}}}
.b{{font-weight:700}}
.badge{{font-size:11.5px;font-weight:700;letter-spacing:.7px;padding:3px 9px;border-radius:8px;text-transform:uppercase;line-height:1.1}}
.card{{background:{c['surface']};border:1px solid {c['border']};border-radius:18px;padding:14px 16px 15px;margin-bottom:10px}}
.chip{{font-size:15px;padding:8px 16px;border-radius:20px;border:1px solid {c['border']};background:{c['surface']};white-space:nowrap;line-height:1}}
.mono{{font-family:M,monospace}}
.scrim{{position:absolute;inset:0;background:{c['scrim']}}}
.dialog{{position:absolute;left:20px;right:20px;background:{c['dialog']};border-radius:26px;padding:22px;box-shadow:0 18px 50px rgba(0,0,0,.28)}}
.opt{{background:{c['alt']};border-radius:14px;padding:12px 14px;margin-bottom:8px}}
.navbar{{position:absolute;bottom:0;left:0;right:0;height:22px;display:flex;justify-content:center;align-items:center}}
.navbar i{{width:120px;height:4px;border-radius:2px;background:{c['text']};opacity:.35}}
"""

def page(c, inner):
    return f"<!doctype html><html><head><meta charset=utf-8><style>{css(c)}</style></head><body>{statusbar(c)}{inner}<div class=navbar><i></i></div></body></html>"

def statusbar(c):
    return f'<div class=status><span>9:41</span><span class=r>{ic("wifi",c["text"],16)}{ic("signal",c["text"],15)}{ic("batt",c["text"],16)}</span></div>'

def badge(c, kind, label):
    col = c[kind]
    return f'<span class=badge style="color:{col};background:{col}26">{label}</span>'

def card(c, kind, label, time, title, preview='', url='', pinned=False, mono=False):
    pin = ic('pin', c['accent'], 16, 'margin-left:8px') if pinned else ''
    u = f'<div style="color:{c["link"]};font-size:14.5px;margin-top:3px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{url}</div>' if url else ''
    pv = ''
    if preview:
        style = 'font-family:M;font-size:13.5px;line-height:1.3' if mono else 'font-size:15.5px'
        pv = f'<div class=dim style="{style};margin-top:5px;white-space:pre-line;display:-webkit-box;-webkit-line-clamp:4;-webkit-box-orient:vertical;overflow:hidden">{preview}</div>'
    return f'''<div class=card><div class=row>{badge(c,kind,label)}{pin}<span style="flex:1"></span><span class=dim style="font-size:13.5px">{time}</span></div>
<div class=b style="font-size:19px;margin-top:10px;line-height:1.22">{title}</div>{u}{pv}</div>'''

def list_screen(c, dark=False):
    chips = ''.join(
        f'<span class=chip style="{"background:"+c["accent"]+";color:"+c["onacc"]+";border-color:transparent;font-weight:700" if i==0 else ""}">{l}</span>'
        for i, l in enumerate(['All', 'Notes', 'Checklists', 'Links', 'Code', 'Voice']))
    cards = ''.join([
        card(c, 'check', 'Checklist · 3/6', 'Today, 9:12 AM', 'Site visit — Jubilee Hills', '☑  Measure duct runs\n☑  Photos of the roof slab\n☐  Check water supply point\n+ 3 more', pinned=True),
        card(c, 'voice', 'Voice', 'Today, 8:47 AM', 'Call the fabricator about the new housing.', 'Ask for the sample by Friday and confirm the colour. Share the drawing on WhatsApp.'),
        card(c, 'voice', 'Voice', 'Yesterday, 7:05 PM', 'రేపు ఉదయం పది గంటలకు సమావేశం.', 'కొత్త నమూనాలను తీసుకురావాలి.'),
        card(c, 'link', 'Link', 'Yesterday, 4:30 PM', 'Atkinson Hyperlegible font', 'Font designed for low-vision readers — free for any use.', url='https://brailleinstitute.org/freefont'),
        card(c, 'code', 'Code', 'Wed, 2 Dec, 11:20 AM', 'Release checklist', 'git tag -a v1.2.0 -m "Jot 1.2"\ngit push origin v1.2.0\n./android/build.sh', mono=True),
    ])
    return page(c, f'''
<div class=row style="padding:14px 10px 4px 22px"><div style="flex:1"><div class=b style="font-size:31px">Notes</div><div class=dim style="font-size:14.5px">12 notes</div></div>
<div style="padding:11px">{ic('text',c['text'])}</div></div>
<div class=row style="margin:10px 16px 4px;background:{c['surface']};border:1px solid {c['border']};border-radius:16px;padding:12px 14px">{ic('search',c['dim'],22)}<span class=dim style="font-size:16.5px;margin-left:10px">Search notes</span></div>
<div class=row style="gap:8px;padding:8px 16px;overflow:hidden">{chips}</div>
<div style="padding:4px 14px 0;height:552px;overflow:hidden">{cards}</div>
<div style="position:absolute;left:0;right:0;bottom:22px;border-top:1px solid {c['border']};background:{c['bg']};padding:10px 8px 10px 12px" class=row>
<div style="width:50px;height:50px;border-radius:16px;background:{c['accent']};display:flex;align-items:center;justify-content:center">{ic('add',c['onacc'],26)}</div>
<div style="flex:1;margin:0 2px 0 10px;height:50px;border-radius:16px;background:{c['surface']};border:1px solid {c['border']};display:flex;align-items:center;padding:0 14px" class=dim><span style="font-size:16.5px">Jot something down…</span></div>
<div style="width:50px;height:50px;display:flex;align-items:center;justify-content:center">{ic('mic',c['voice'],26)}</div></div>''')

def topbar(c):
    return f'''<div class=row style="padding:6px 6px 2px"><div style="padding:11px">{ic('back',c['text'])}</div><span style="flex:1"></span>
{''.join(f'<div style="padding:11px">{ic(n,col)}</div>' for n,col in [('mic',c['voice']),('clock',c['text']),('pin',c['accent']),('share',c['text']),('delete',c['text'])])}</div>'''

def checklist_screen(c):
    items = [(True,'Measure duct runs'),(True,'Photos of the roof slab'),(True,'Note the electrical panel location'),(False,'Check water supply point'),(False,'Confirm ceiling height with the architect'),(False,'Share the site layout with the team')]
    rows = ''.join(f'''<div class=row style="align-items:flex-start;padding:2px 0"><div style="padding:9px 10px 0 0">{ic('cbon' if d else 'cboff', c['accent'] if d else c['dim'], 24)}</div>
<div style="flex:1;font-size:17.5px;padding:10px 0;{'text-decoration:line-through;opacity:.5' if d else ''}">{t}</div><div style="padding:12px">{ic('close',c['dim']+'AA',18)}</div></div>''' for d,t in items)
    return page(c, topbar(c) + f'''<div style="padding:6px 22px">
<div class=row style="align-items:flex-start">{badge(c,'check','Checklist')}<div class=dim style="font-size:13.5px;margin-left:10px">Created Fri, 4 Dec 2026 · 9:12 AM<br>Edited Today, 9:40 AM</div></div>
<div class=b style="font-size:25px;margin-top:16px">Site visit — Jubilee Hills</div>
<div class=dim style="font-size:14px;margin:10px 0 6px">3 of 6 done</div>{rows}
<div class=row style="padding:10px 4px;color:{c['accent']}">{ic('add',c['accent'],24,'margin-right:12px')}<span class=b style="font-size:17px">Add item</span></div></div>''')

def voice_screen(c):
    under = list_screen(c).split('<body>')[1].split('</body>')[0]
    return page(c, f'''<div style="position:absolute;inset:0">{under}</div><div class=scrim></div>
<div class=dialog style="top:118px;text-align:center">
<div class=b style="font-size:21px">Voice note</div><div class=dim style="font-size:14.5px;margin-top:4px">Listening…</div>
<div style="height:140px;margin:8px auto;position:relative;width:140px">
<div style="position:absolute;left:4px;top:4px;width:132px;height:132px;border-radius:50%;background:{c['voice']}30"></div>
<div style="position:absolute;left:32px;top:32px;width:76px;height:76px;border-radius:50%;background:{c['voice']};display:flex;align-items:center;justify-content:center">{ic('mic','#fff',36)}</div></div>
<div style="text-align:left;background:{c['alt']};border-radius:14px;padding:14px;height:170px;font-size:18px">Call the fabricator about the new housing. Ask for the sample by Friday <span class=dim>and confirm the colour</span></div>
<div class=dim style="font-size:13.5px;margin-top:10px">Pauses are fine — it keeps listening until you tap Done.</div>
<div style="display:inline-block;margin-top:12px;padding:8px 14px;border-radius:18px;background:{c['accent']}1F;color:{c['accent']};font-size:14.5px;font-weight:700">🌐&nbsp; Phone default · English (India) &nbsp;▾</div>
<div class=row style="justify-content:flex-end;gap:30px;margin-top:20px;color:{c['accent']};font-size:15px;font-weight:700;letter-spacing:.5px;padding-right:6px"><span>CANCEL</span><span>DONE</span></div></div>''')

def lang_screen(c):
    def row(nat, en, sel=False, font=''):
        return f'''<div style="padding:10px 12px;border-radius:12px;{('background:'+c['accent']+'1F') if sel else ''}"><div class=b style="font-size:16.5px;{('color:'+c['accent']) if sel else ''};{font}">{nat}{'  ✓' if sel else ''}</div><div class=dim style="font-size:13.5px">{en}</div></div>'''
    h = lambda t: f'<div class="dim b" style="font-size:12.5px;letter-spacing:1px;padding:14px 4px 4px">{t}</div>'
    under = list_screen(c).split('<body>')[1].split('</body>')[0]
    return page(c, f'''<div style="position:absolute;inset:0">{under}</div><div class=scrim></div>
<div class=dialog style="top:56px;bottom:56px;overflow:hidden;padding:20px">
<div class=b style="font-size:21px">Voice language</div><div class=dim style="font-size:13.5px;margin:2px 0 10px">112 languages supported by your phone's speech service</div>
<div style="background:{c['alt']};border-radius:12px;padding:10px 14px;font-size:16px" class=dim>Search languages</div>
{row('Phone default','Follows your phone: English (India) · English (India)',True)}
{h('RECENT')}{row('తెలుగు (భారతదేశం)','Telugu (India) · te-IN')}{row('हिन्दी (भारत)','Hindi (India) · hi-IN')}
{h('ALL LANGUAGES')}{row('Afrikaans (Suid-Afrika)','Afrikaans (South Africa) · af-ZA')}{row('العربية (الإمارات العربية المتحدة)','Arabic (United Arab Emirates) · ar-AE')}{row('বাংলা (ভারত)','Bengali (India) · bn-IN')}{row('中文 (中国)','Chinese (China) · zh-CN')}
</div>''')

def share_screen(c):
    opts = [('Share checklist','☐ / ☑ list — reads well in WhatsApp, SMS, email'),('Share only what\'s left','Just the unchecked items — handy for errands'),
            ('Share as Markdown file (.md)','Opens as a real checklist in Notion, Obsidian, GitHub'),('Copy to clipboard','Paste anywhere')]
    o = ''.join(f'<div class=opt><div class=b style="font-size:16.5px">{t}</div><div class=dim style="font-size:14px;margin-top:2px">{h}</div></div>' for t,h in opts)
    under = checklist_screen(c).split('<body>')[1].split('</body>')[0]
    return page(c, f'''<div style="position:absolute;inset:0">{under}</div><div class=scrim></div>
<div class=dialog style="top:150px"><div class=b style="font-size:21px">Share checklist</div><div class=dim style="font-size:15px;margin:2px 0 10px">Site visit — Jubilee Hills</div>
<div class=row style="font-size:15.5px;margin:0 0 12px -2px">{ic('cbon',c['accent'],24,'margin-right:10px')}Include timestamp</div>{o}</div>''')

def code_screen(c):
    code = '''# Android — no Gradle needed
sudo apt install aapt apksigner \\
  dalvik-exchange zipalign \\
  android-sdk-platform-23
./android/build.sh

# iOS
brew install xcodegen
cd ios &amp;&amp; xcodegen generate'''
    return page(c, topbar(c) + f'''<div style="padding:6px 22px">
<div class=row style="align-items:flex-start">{badge(c,'code','Code')}<div class=dim style="font-size:13.5px;margin-left:10px">Created Wed, 2 Dec 2026 · 11:20 AM</div></div>
<div class=b style="font-size:25px;margin-top:16px">Build commands</div>
<div class=mono style="margin-top:14px;background:{c['alt']};border:1px solid {c['border']};border-radius:14px;padding:14px;font-size:15px;line-height:1.45;white-space:pre-wrap">{code}</div></div>''')

SCREENS = {
    '01-notes': (LIGHT, list_screen), '02-voice-to-text': (LIGHT, voice_screen), '03-languages': (LIGHT, lang_screen),
    '04-checklist': (LIGHT, checklist_screen), '05-share-by-type': (LIGHT, share_screen), '06-dark-mode': (DARK, list_screen),
    '07-code-dark': (DARK, code_screen),
}

if __name__ == '__main__':
    os.makedirs('out', exist_ok=True)
    for name, (c, fn) in SCREENS.items():
        html = f'{name}.html'
        os.makedirs('html', exist_ok=True)
        open(html, 'w').write(fn(c))
        subprocess.run(['google-chrome', '--headless=new', '--no-sandbox', '--disable-gpu', '--hide-scrollbars',
                        '--force-device-scale-factor=2.5', '--window-size=412,892', '--virtual-time-budget=3000',
                        f'--screenshot=out/{name}.png', f'file://{os.path.abspath(html)}'],
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, check=True)
        print('rendered', name)
