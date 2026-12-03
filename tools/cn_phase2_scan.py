"""Read-only DEX class-definition and string inventory; Python standard library only."""
import re, struct, sys, zipfile
CLASSES = ['com.tencent.mm.ui.LauncherUI','com.tencent.mm.ui.ProfileDispatchTouchEventLayout','com.tencent.mm.ui.LauncherUIBottomTabView','com.tencent.mm.plugin.profile.ui.ContactInfoUI','com.tencent.mm.plugin.gallery.ui.GalleryEntryUI','com.tencent.mm.plugin.gallery.ui.AlbumPreviewUI','com.tencent.mm.plugin.gallery.ui.ImagePreviewUI','com.tencent.mm.ui.conversation.ConversationFolderItemView','iq5.a1','iq5.s','oq5.o','wx5.s0','wx5.c','com.tencent.mm.storage.f9','com.tencent.mm.ui.chatting.gallery.yg','com.tencent.mm.ui.chatting.gallery.hh','com.tencent.mm.ui.chatting.gallery.u1','com.tencent.mm.ui.chatting.gallery.rh','du4.m']
STRINGS=['Contact_User','send_raw_img','max_select_count']
def scan(apk):
    classes={x:[] for x in CLASSES}; strings={x:[] for x in STRINGS}
    with zipfile.ZipFile(apk) as z:
        names=sorted(n for n in z.namelist() if re.fullmatch(r'classes(?:\d+)?\.dex',n))
        for n in names:
            b=z.read(n)
            def u(o): return struct.unpack_from('<I',b,o)[0]
            if b[:4]!=b'dex\n': raise ValueError(n)
            ns,so,nt,to=struct.unpack_from('<IIII',b,56); nc,co=struct.unpack_from('<II',b,96)
            def s(i):
                p=u(so+4*i)
                while b[p]&128:p+=1
                p+=1; return b[p:b.index(0,p)]
            target={('L'+x.replace('.','/')+';').encode():x for x in CLASSES}
            for j in range(nc):
                raw=s(u(to+4*u(co+32*j)))
                if raw in target:classes[target[raw]].append(n)
            wanted={x.encode():x for x in STRINGS}
            for j in range(ns):
                raw=s(j)
                if raw in wanted:strings[wanted[raw]].append(n)
        print('DEX count:',len(names))
        for x,v in classes.items():print('CLASS',x,','.join(v) if v else 'ABSENT')
        for x,v in strings.items():print('STRING',x,','.join(v) if v else 'ABSENT')
if __name__=='__main__':scan(sys.argv[1])
