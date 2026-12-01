"""Manually specified conceptual diagrams; no source-code introspection.
Run with Python and ReportLab to regenerate the vector PDFs alongside this file.
"""
from pathlib import Path
from math import atan2, cos, sin, pi
from reportlab.pdfgen import canvas
from reportlab.lib.colors import HexColor, white

OUT = Path(__file__).parent
INK = HexColor('#233A4B')
BLUE = HexColor('#EAF1F6')
ACCENT = HexColor('#CFEBE6')
MUTED = HexColor('#526779')


def start(name, w=900, h=540):
    c = canvas.Canvas(str(OUT / (name + '.pdf')), pagesize=(w, h))
    c.setStrokeColor(INK); c.setFillColor(INK); c.setLineWidth(1.3)
    return c


def text(c, x, y, value, size=13, bold=False, center=False):
    c.setFillColor(INK); c.setFont('Helvetica-Bold' if bold else 'Helvetica', size)
    (c.drawCentredString if center else c.drawString)(x, y, value)


def box(c, x, y, w, h, title, rows=(), fill=BLUE, stereotype=None):
    c.setFillColor(fill); c.setStrokeColor(INK); c.rect(x, y, w, h, fill=1, stroke=1)
    if stereotype:
        text(c, x+w/2, y+h-18, stereotype, 11, center=True)
        text(c, x+w/2, y+h-36, title, 13, True, True)
        split=y+h-44
    else:
        text(c, x+w/2, y+h-20, title, 13, True, True); split=y+h-29
    if rows:
        c.line(x, split, x+w, split)
        for i, row in enumerate(rows): text(c, x+8, split-17-i*17, row, 12)


def line(c, points, arrow=False, dashed=False, label=None, labelxy=None):
    c.setStrokeColor(INK); c.setFillColor(INK); c.setDash(5, 4) if dashed else c.setDash()
    p=c.beginPath();p.moveTo(*points[0]);
    for xy in points[1:]: p.lineTo(*xy)
    c.drawPath(p); c.setDash()
    if arrow:
        x,y=points[-1]; a,b=points[-2]; angle=atan2(y-b,x-a)
        c.line(x,y,x-9*cos(angle-pi/6),y-9*sin(angle-pi/6));c.line(x,y,x-9*cos(angle+pi/6),y-9*sin(angle+pi/6))
    if label and labelxy: text(c,*labelxy,label,11,center=True)


def finish(c): c.showPage();c.save()

# Use cases: a single actor, functions grouped by intended goal, no dependency inferred from code.
c=start('use-cases', 900, 590)
c.setStrokeColor(INK);c.rect(170,38,710,520);text(c,525,535,'Catalogo multimediale locale',17,True,True)
# actor
c.circle(78,345,15);c.line(78,330,78,277);c.line(51,310,105,310);c.line(78,277,55,247);c.line(78,277,101,247);text(c,78,225,'Utente',14,True,True)
ucs=[('UC-P01  Gestire profilo', 350,470),('UC-C01  Consultare catalogo',350,380),('UC-C02  Cercare film',350,290),('UC-C03  Gestire preferenze',350,200),('UC-C05  Consultare consigliati',350,110),('UC-G01  Gestire film',700,470),('UC-G02  Gestire autore',700,380),('UC-G03  Creare genere',700,290),('UC-C04  Eliminare genere',700,200),('UC-R01  Riprodurre film',700,110)]
# Lines fan from actor through left boundary; right-side goals use top/bottom elbow corridor
for i,(label,x,y) in enumerate(ucs):
    if x==350: line(c,[(103,310),(x-145,y)])
    else: line(c,[(103,310),(140,310),(140,65),(535,65),(535,y),(x-145,y)])
for label,x,y in ucs:
    c.setFillColor(ACCENT if label.startswith('UC-R') else BLUE);c.ellipse(x-145,y-28,x+145,y+28,fill=1,stroke=1);text(c,x,y-4,label,12,True,True)
finish(c)

# Package dependency diagram: arrows point from client to supplier.
c=start('packages', 900, 530)
box(c,325,420,250,75,'catalogo / Main',('Composizione delle dipendenze',),ACCENT)
box(c,40,290,245,88,'ui',('Swing / JavaFX','Finestre, form, proiezioni'))
box(c,40,152,245,82,'film.application',('Controller, ricerca, playback source',))
box(c,330,290,250,88,'framework.application',('CatalogService, CatalogOverview',))
box(c,330,152,250,82,'application.repository',('Porte di persistenza',))
box(c,330,25,250,82,'framework.domain',('Profili, media, autori, sezioni',),ACCENT)
box(c,640,290,235,88,'persistence.hibernate',('Adapter, session factory',))
box(c,640,152,235,82,'hibernate.entity',('Entita ORM e associazioni',))
box(c,640,25,235,82,'persistence.memory',('Adapter per i test',))
line(c,[(325,457),(160,457),(160,378)],True,True);line(c,[(575,457),(757,457),(757,378)],True,True)
line(c,[(162,290),(162,234)],True,True);line(c,[(285,333),(330,333)],True,True);line(c,[(285,190),(304,190),(304,312),(330,312)],True,True)
line(c,[(455,290),(455,234)],True,True);line(c,[(455,152),(455,107)],True,True)
line(c,[(640,335),(580,335)],True,True);line(c,[(757,290),(757,234)],True,True)
line(c,[(640,306),(610,306),(610,195),(580,195)],True,True)
line(c,[(640,71),(600,71),(600,171),(580,171)],True,True)
line(c,[(250,152),(250,66),(330,66)],True,True)
finish(c)

# Domain associations: lines represent conceptual associations, kept as UUID references in Java.
c=start('domain',900,540)
box(c,55,330,320,165,'CatalogProfile',('id: UUID','name: String','photoPath, avatarColorHex [0..1]','preferredMediaIds: Set<UUID>','preferredAuthorIds: Set<UUID>'),ACCENT)
box(c,530,320,315,175,'CatalogMedia',('id: UUID; filePath: Path','title: String; description [0..1]','coverPath, coverColorHex [0..1]','authorId: UUID [0..1]','sectionIds: Set<UUID>'),ACCENT)
box(c,55,55,320,150,'CatalogAuthor',('id: UUID; name: String','photoPath [0..1]','description, avatarColorHex [0..1]'),ACCENT)
box(c,530,55,315,150,'CatalogSection',('id: UUID; name: String','normalizedName(name): String','namesEqual(first, second): boolean'),ACCENT)
line(c,[(375,410),(530,410)]);text(c,390,421,'0..*',12);text(c,493,421,'0..*',12);text(c,452,391,'preferiti',12,center=True)
line(c,[(205,330),(205,205)]);text(c,216,310,'0..*',12);text(c,216,215,'0..*',12);text(c,134,265,'preferiti',12)
line(c,[(530,348),(445,348),(445,130),(375,130)]);text(c,495,360,'0..*',12);text(c,386,142,'0..1',12);text(c,460,255,'autore',12)
line(c,[(690,320),(690,205)]);text(c,700,300,'0..*',12);text(c,700,215,'0..*',12);text(c,625,260,'generi',12)
text(c,450,20,'Associazioni concettuali; in implementazione i riferimenti sono UUID, non oggetti bidirezionali.',11,center=True)
finish(c)

# Service detail (ports/adapters), representative operations rather than exhaustive signatures.
c=start('services',900,520)
box(c,295,376,310,114,'CatalogService',('createProfile / updateProfile','addMedia / saveAuthorWithMedia','createSection / browse / preferMedia'),ACCENT)
ports=[('CatalogProfileRepository','save / findById / delete'),('CatalogMediaRepository','save / findAll'),('CatalogAuthorRepository','saveWithMedia / findAll'),('CatalogSectionRepository','saveWithMedia / delete')]
for i,(name,methods) in enumerate(ports):
    x=12+i*222;box(c,x,218,210,90,name,(methods,),stereotype='<<interface>>')
    line(c,[(450,376),(450,342),(x+105,342),(x+105,308)],True,True)
    short=name.removeprefix('Catalog').removesuffix('Repository')
    box(c,x,112,210,70,'HibernateCatalog'+short,('Repository',),BLUE)
    box(c,x,12,210,70,'InMemoryCatalog'+short,('Repository',),BLUE)
    line(c,[(x+105,182),(x+105,218)],True,True)
    line(c,[(x+30,82),(x+30,103),(x+8,103),(x+8,240),(x,240)],True,True)
finish(c)

# Relation model: explicit junction relations and nullable foreign key.
c=start('database',900,550)
box(c,28,390,250,122,'catalog_profiles',('PK id','name, photo_path','avatar_color'),ACCENT)
box(c,625,390,250,122,'catalog_authors',('PK id','name, photo_path','description, avatar_color'),ACCENT)
box(c,325,215,250,140,'catalog_media',('PK id; title, file_path','description, cover_path','cover_color','FK author_id [nullable]'),ACCENT)
box(c,625,35,250,112,'catalog_sections',('PK id','name','UNIQUE normalized_name'),ACCENT)
box(c,28,215,250,105,'profile_preferred_media',('PK/FK profile_id','PK/FK media_id'))
box(c,325,390,250,105,'profile_preferred_authors',('PK/FK profile_id','PK/FK author_id'))
box(c,325,35,250,105,'media_sections',('PK/FK media_id','PK/FK section_id'))
for p in [[(153,390),(153,320)],[(278,267),(325,267)],[(278,450),(325,450)],[(575,450),(625,450)],[(575,320),(750,320),(750,390)],[(450,215),(450,140)],[(575,87),(625,87)]]:line(c,p,True)
text(c,450,179,'1 : N',11,center=True);text(c,690,337,'0..1 autore / N media',11,center=True)
finish(c)

# Page navigation: routes between screens, arrows express next screen.
c=start('navigation',900,460)
box(c,35,300,200,65,'S1 - Profili',('Seleziona / +',),ACCENT)
box(c,35,170,200,65,'S2 - Form profilo',('Crea / modifica',))
box(c,350,300,200,65,'S3 - Catalogo',('Ricerca e gruppi',),ACCENT)
box(c,350,170,200,65,'S4 - Dettaglio film',('Cuori, modifica, Play',))
box(c,350,40,200,65,'S5 - Player',('Pausa, seek, volume',))
box(c,665,365,200,65,'S6 - Form film',('Aggiungi / modifica',))
box(c,665,255,200,65,'S7 - Form genere',('Nome e film esistenti',))
box(c,665,145,200,65,'S8 - Griglia autori',('Cuori e matita',))
box(c,665,35,200,65,'S9 - Form autore',('Nome, foto, opere',))
line(c,[(235,331),(350,331)],True,label='selezione',labelxy=(292,340));line(c,[(135,300),(135,235)],True,label='+',labelxy=(145,263));line(c,[(350,307),(260,307),(260,202),(235,202)],True,label='impostazioni',labelxy=(301,215))
line(c,[(450,300),(450,235)],True,label='film',labelxy=(475,264));line(c,[(450,170),(450,105)],True,label='Play',labelxy=(474,136))
line(c,[(550,340),(607,340),(607,397),(665,397)],True);line(c,[(550,320),(665,287)],True);line(c,[(550,307),(620,307),(620,177),(665,177)],True)
line(c,[(550,190),(594,190),(594,378),(665,378)],True);line(c,[(765,145),(765,100)],True)
line(c,[(550,300),(575,300),(575,68),(665,68)],True);text(c,450,13,'Indietro o salvataggio: ritorno alla schermata chiamante; ricerca resta in S3.',11,center=True)
finish(c)
# Detailed collaboration: UI invokes the framework and specializes its read view.
c=start('film-ui',900,500)
box(c,325,395,250,86,'CatalogApplicationWindow',('coordinates views and profile',),ACCENT)
box(c,32,260,250,93,'CatalogRowsPanel',('render rows / search','opens FilmDetailsOverlay'))
box(c,325,260,250,93,'FilmDetailsOverlay',('shows Entry / toggle favorite','opens integrated playback'))
box(c,618,260,250,93,'ContentEditorPanel',('builds media or author values','calls CatalogService'))
box(c,32,100,250,96,'FilmCatalogController',('rows(profileId, query)','setFilmFavorite / setAuthorFavorite'),ACCENT)
box(c,325,100,250,96,'FilmPlayerDialog',('open / dispose','hosts JFXPanel + MediaPlayer'))
box(c,618,100,250,96,'FilmPlaybackSource',('resolve(Path): URI','validates local playable reference'),ACCENT)
line(c,[(378,395),(158,353)],True,True);line(c,[(450,395),(450,353)],True,True);line(c,[(525,395),(743,353)],True,True)
line(c,[(157,260),(157,196)],True,True);line(c,[(325,302),(302,302),(302,150),(282,150)],True,True)
line(c,[(450,260),(450,196)],True,True);line(c,[(575,147),(618,147)],True,True)
text(c,450,42,'Il controller usa CatalogService e FilmSearchQuery; il decoder non e una porta del framework.',12,center=True)
finish(c)

# Mapping responsibility: split Java domain values and persistence entities.
c=start('mapping',900,430)
box(c,325,322,250,78,'HibernateCatalogDatabase',('SessionFactory; read / write',),ACCENT)
for i,(kind,fields) in enumerate([('Profile',('preferiti media/autori','photoPath, avatarColorHex')),('Media',('author 0..1; sections 0..*','filePath, coverPath, coverColorHex')),('Author',('name, description','photoPath, avatarColorHex')),('Section',('name','normalizedName univoco'))]):
    x=12+i*222
    box(c,x,183,210,89,'HibernateCatalog'+kind,('Repository','Mapping dominio <-> ORM'))
    box(c,x,42,210,94,kind+'Entity',fields,ACCENT,stereotype='<<entity>>')
    line(c,[(x+105,272),(x+105,300),(450,300),(450,322)],True,True)
    line(c,[(x+105,183),(x+105,136)],True,True)
finish(c)
