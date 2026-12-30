from pathlib import Path
d=Path('code/smali/kr/abyss/helper')
p=d/'MacroService$4.smali'
s=p.read_text()
for engine,name,fact,act in [('Engine','abyss','p6','p1'),('RaidEntryEngine','raid','p7','p3')]:
 mark=f'->step(Lkr/abyss/helper/{engine}$Facts;J)Ljava/lang/String;\n\n    move-result-object {act}'
 assert s.count(mark)==1
 s=s.replace(mark,mark+f'''
    iget-object v0, p0, Lkr/abyss/helper/MacroService$4;->this$0:Lkr/abyss/helper/MacroService;
    invoke-static {{v0, p5, p2, {fact}, {act}}}, Lkr/abyss/helper/LearnBattle;->{name}(Lkr/abyss/helper/MacroService;Landroid/graphics/Bitmap;Lkr/abyss/helper/ScreenGeometry;Lkr/abyss/helper/{engine}$Facts;Ljava/lang/String;)V
''')
p.write_text(s)
p=d/'MacroService.smali';s=p.read_text();mark='    const-wide/16 v15, 0x46\n\n    move/from16 v2, p4'
assert s.count(mark)==1
s=s.replace(mark,'''    invoke-static {v12}, Lkr/abyss/helper/LearnBattle;->extend(Landroid/graphics/Path;)Z
    move-result v2
    if-eqz v2, :regular_touch
    const-wide/16 v15, 0xb4
    goto :cond_4
    :regular_touch
'''+mark)
p.write_text(s)
