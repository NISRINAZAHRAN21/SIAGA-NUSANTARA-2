package id.siaga.nusantara;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    final int BG=Color.parseColor("#F4F2EC"),WHITE=Color.WHITE,INK=Color.parseColor("#4B4038"),MUTED=Color.parseColor("#756B62"),TEAL=Color.parseColor("#335749"),RED=Color.parseColor("#C9432D"),ORANGE=Color.parseColor("#A94D35"),LINE=Color.parseColor("#D6D0C4"),PALE=Color.parseColor("#E9EFEA"),SOFT_RED=Color.parseColor("#F8EAE5");
    LinearLayout root,body,nav; TextView subtitle; ScrollView scroll; int tab=0,morePage=0; boolean busy=false,active=false; long last=0;
    final ExecutorService io=Executors.newSingleThreadExecutor(); final Handler timer=new Handler(Looper.getMainLooper());
    List<Data.Quake> latest=new ArrayList<>(),felt=new ArrayList<>(),big=new ArrayList<>();List<Data.Alert> alerts=new ArrayList<>();JSONObject weather;String qErr="Belum dimuat",fErr="Belum dimuat",bErr="Belum dimuat",aErr="Belum dimuat",wErr="Belum dimuat";Data.Place place;
    final Runnable tick=new Runnable(){public void run(){if(active){refresh();timer.postDelayed(this,60000);}}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(WHITE);
        getWindow().setNavigationBarColor(WHITE);
        place=Data.place(this);
        Monitor.channel(this);
        if(Data.prefs(this).getBoolean("monitor",false))Monitor.schedule(this);
        build();
    }

    @Override protected void onStart(){super.onStart();active=true;timer.removeCallbacks(tick);timer.post(tick);}
    @Override protected void onStop(){active=false;timer.removeCallbacks(tick);super.onStop();}
    @Override protected void onDestroy(){io.shutdownNow();super.onDestroy();}
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable shape(int c,int radius){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(radius));return g;}
    TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);
        t.setText(s);
        t.setTextSize(Math.max(size,13));
        t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setLineSpacing(dp(4),1.04f);
        t.setIncludeFontPadding(true);
        return t;
    }

    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    void add(LinearLayout l,View v,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);l.addView(v,p);}
    void label(LinearLayout l,String s,int size,int color,boolean bold,int top){add(l,text(s,size,color,bold),top);}
    LinearLayout card(int color){
        LinearLayout l=column();
        l.setPadding(dp(18),dp(17),dp(18),dp(17));
        GradientDrawable bg=shape(color,20);
        if(color==WHITE)bg.setStroke(dp(1),LINE);
        l.setBackground(bg);
        l.setElevation(dp(2));
        l.setClipToOutline(true);
        add(body,l,12);
        return l;
    }

    void heading(String s){label(body,s,20,INK,true,22);}

    void button(LinearLayout l,String title,Runnable action,boolean primary){
        actionButton(l,title,action,primary?TEAL:PALE,primary?WHITE:TEAL);
    }
    void dangerButton(LinearLayout l,String title,Runnable action){actionButton(l,title,action,RED,WHITE);}
    void actionButton(LinearLayout l,String title,Runnable action,int background,int foreground){
        TextView b=text(title,16,foreground,true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(52));
        b.setPadding(dp(16),dp(14),dp(16),dp(14));
        GradientDrawable bg=shape(background,14);
        if(background==PALE)bg.setStroke(dp(1),Color.parseColor("#D7E1D9"));
        b.setBackground(bg);
        b.setFocusable(true);
        b.setClickable(true);
        b.setOnClickListener(v->action.run());
        add(l,b,10);
    }

    void open(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){toast("Tidak ada aplikasi pembuka tautan");}}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    void build(){
        root=column();
        root.setBackgroundColor(BG);
        root.setLayoutParams(new ViewGroup.LayoutParams(-1,-1));
        if(Build.VERSION.SDK_INT>=35){
            root.setOnApplyWindowInsetsListener((v,in)->{
                android.graphics.Insets z=in.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(z.left,z.top,z.right,z.bottom);
                return in;
            });
        }else{
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        LinearLayout header=new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18),dp(12),dp(18),dp(12));
        header.setBackgroundColor(WHITE);
        ImageView logo=new ImageView(this);
        logo.setImageResource(R.drawable.ic_shield);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        header.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(44)));
        LinearLayout brand=column();
        brand.setPadding(dp(11),0,dp(6),0);
        brand.addView(text("Siaga Nusantara",21,INK,true));
        subtitle=text("",13,MUTED,false);
        add(brand,subtitle,2);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView refreshButton=text("↻",25,TEAL,true);
        refreshButton.setGravity(Gravity.CENTER);
        refreshButton.setBackground(shape(PALE,16));
        refreshButton.setMinWidth(dp(48));
        refreshButton.setMinHeight(dp(48));
        refreshButton.setContentDescription("Perbarui data");
        refreshButton.setOnClickListener(v->refresh());
        header.addView(refreshButton,new LinearLayout.LayoutParams(dp(48),dp(48)));
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        body=column();
        body.setPadding(dp(16),dp(6),dp(16),dp(28));
        scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(WHITE);
        nav.setPadding(dp(6),dp(6),dp(6),dp(8));
        nav.setElevation(dp(10));
        root.addView(nav,new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);
        render();
    }

    void render(){
        body.removeAllViews();
        nav.removeAllViews();
        String status=busy?"Memperbarui data…":last==0?"Pilih lokasi untuk memulai":"Terakhir diperbarui "+new java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date(last));
        subtitle.setText(place.valid()?place.name+" • "+status:status);
        String[] names={"Beranda","Pantau","Panduan","Riwayat","Lainnya"};
        int[] icons={R.drawable.ic_nav_home,R.drawable.ic_nav_pulse,R.drawable.ic_nav_guide,R.drawable.ic_nav_history,R.drawable.ic_nav_more};
        for(int i=0;i<names.length;i++){
            final int j=i;
            LinearLayout item=column();
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(3),dp(5),dp(3),dp(5));
            item.setMinimumHeight(dp(60));
            item.setBackground(shape(tab==i?PALE:WHITE,14));
            ImageView icon=new ImageView(this);
            icon.setImageResource(icons[i]);
            icon.setColorFilter(tab==i?TEAL:MUTED);
            icon.setContentDescription(names[i]);
            item.addView(icon,new LinearLayout.LayoutParams(dp(23),dp(23)));
            TextView t=text(names[i],12,tab==i?TEAL:MUTED,tab==i);
            t.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);
            tp.topMargin=dp(3);
            item.addView(t,tp);
            item.setFocusable(true);
            item.setContentDescription(names[i]);
            item.setOnClickListener(v->{tab=j;if(j==4)morePage=0;render();scroll.scrollTo(0,0);});
            LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,dp(62),1);
            np.setMargins(dp(2),0,dp(2),0);
            nav.addView(item,np);
        }
        if(tab==0)home();
        else if(tab==1)monitor();
        else if(tab==2)guides();
        else if(tab==3)history();
        else if(morePage==1)contacts();
        else if(morePage==2)settings();
        else more();
    }

    void refresh(){if(busy||isFinishing())return;busy=true;subtitle.setText(place.name+" • Memperbarui…");final Data.Place p=place;io.execute(()->{List<Data.Quake> q=new ArrayList<>(),f=new ArrayList<>(),b=new ArrayList<>();List<Data.Alert> a=new ArrayList<>();JSONObject w=null;String qe="",fe="",be="",ae="",we="";try{q=Data.quakes("autogempa.json");}catch(Exception e){qe="Gagal mengambil gempa terbaru";}try{b=Data.quakes("gempaterkini.json");if(sameLocation(p))Monitor.quakeAlerts(this,p,b);}catch(Exception e){be="Gagal mengambil gempa M 5+";}try{f=Data.quakes("gempadirasakan.json");}catch(Exception e){fe="Gagal mengambil gempa dirasakan";}try{a=Data.alerts(p);if(sameLocation(p))Monitor.weatherAlerts(this,a);}catch(Exception e){ae="Peringatan cuaca tidak dapat diverifikasi";}try{if(p.valid())w=Data.weather(p);else we="Pilih lokasi untuk melihat cuaca";}catch(Exception e){we="Cuaca tidak dapat dimuat";}final List<Data.Quake> qq=q,ff=f,bb=b;final List<Data.Alert> aa=a;final JSONObject ww=w;final String x=qe,y=fe,z=be,u=ae,v=we;runOnUiThread(()->{busy=false;if(isDestroyed())return;if(place!=p){refresh();return;}latest=qq;felt=ff;big=bb;alerts=aa;weather=ww;qErr=x;fErr=y;bErr=z;aErr=u;wErr=v;last=System.currentTimeMillis();if(tab<2)render();else subtitle.setText(place.name+" • Pemeriksaan selesai");});});}
    void home(){
        LinearLayout hero=card(TEAL);
        label(hero,"PUSAT INFORMASI BENCANA",13,Color.WHITE,true,0);
        label(hero,"Siap lebih awal.\nLindungi diri dan keluarga.",27,Color.WHITE,true,8);
        label(hero,"Pantau informasi gempa, cuaca, dan langkah keselamatan dari satu aplikasi.",15,Color.WHITE,false,8);
        button(hero,"Pelajari panduan keselamatan",()->navTo(2),false);
        LinearLayout loc=card(WHITE);
        label(loc,"LOKASI PEMANTAUAN",13,TEAL,true,0);
        label(loc,place.name,19,INK,true,5);
        if(!place.valid())label(loc,"Atur lokasi agar aplikasi dapat memeriksa informasi cuaca dan peringatan setempat.",14,MUTED,false,5);
        else label(loc,"Lokasi tersimpan untuk pemeriksaan cuaca dan peringatan.",14,MUTED,false,5);
        button(loc,"Atur lokasi",()->goMore(2),false);
        LinearLayout emergency=card(SOFT_RED);
        label(emergency,"BUTUH BANTUAN DARURAT?",13,RED,true,0);
        label(emergency,"Hubungi petugas jika ada ancaman langsung.",15,INK,false,5);
        dangerButton(emergency,"Buka dialer 112",()->dial("112"));
        heading("Peringatan untuk lokasi Anda");
        localAlerts();
        heading("Cuaca saat ini");
        weatherCard(false);
        heading("Gempa terbaru Indonesia");
        if(!qErr.isEmpty())error(qErr);
        else if(latest.isEmpty())error("Data gempa belum tersedia");
        else quakeCard(latest.get(0));
        button(body,"Lihat semua pemantauan",()->navTo(1),true);
        button(body,"Lihat nomor bantuan lainnya",()->goMore(1),false);
        button(body,"Perbarui data sekarang",()->refresh(),false);
    }

    void error(String msg){
        LinearLayout c=card(SOFT_RED);
        label(c,msg,15,RED,true,0);
        label(c,"Informasi belum dapat dipastikan. Periksa kembali kanal resmi BMKG atau BPBD.",14,INK,false,5);
    }

    void localAlerts(){
        if(!place.valid()){error("Lokasi belum dipilih. Atur lokasi untuk melihat peringatan setempat.");return;}
        if(!aErr.isEmpty()){error(aErr);return;}
        int n=0;
        for(Data.Alert a:alerts)if(a.local){alertCard(a);n++;}
        if(n==0){
            LinearLayout c=card(WHITE);
            label(c,"Belum ada peringatan yang cocok dengan lokasi tersimpan.",16,TEAL,true,0);
            label(c,"Ini bukan jaminan wilayah aman. Tetap perhatikan tanda bahaya dan pengumuman petugas.",14,MUTED,false,5);
        }
    }

    void alertCard(Data.Alert a){
        LinearLayout c=card(a.local?SOFT_RED:WHITE);
        label(c,a.local?"PERINGATAN CUACA • LOKASI COCOK":"PERINGATAN CUACA • LOKASI LAIN",13,RED,true,0);
        label(c,a.title,18,INK,true,6);
        label(c,a.desc,15,INK,false,6);
        label(c,"Wilayah: "+a.area+"\nBerakhir: "+a.expires+"\nTingkat peringatan: "+a.severity+" • Sumber: BMKG",13,MUTED,false,8);
    }

    void weatherCard(boolean daily){
        if(weather==null){error(wErr.isEmpty()?"Data cuaca belum tersedia":wErr);return;}
        try{
            JSONObject c=weather.getJSONObject("current");
            LinearLayout k=card(WHITE);
            label(k,"KONDISI CUACA",13,TEAL,true,0);
            label(k,Data.weatherName(c.optInt("weather_code",-1)),17,INK,true,5);
            label(k,Data.num(c.optDouble("temperature_2m"))+" °C",40,INK,true,2);
            label(k,"Suhu yang terasa: "+Data.num(c.optDouble("apparent_temperature"))+" °C",15,MUTED,false,3);
            label(k,"Kelembapan: "+Data.num(c.optDouble("relative_humidity_2m"))+"%",15,INK,false,5);
            label(k,"Angin: "+Data.num(c.optDouble("wind_speed_10m"))+" km/jam",15,INK,false,3);
            label(k,"Hujan saat ini: "+Data.num(c.optDouble("precipitation"))+" mm",15,INK,false,3);
            label(k,"Diperbarui menurut waktu model: "+c.optString("time")+"\nSumber: Open-Meteo (hasil model prakiraan, bukan alat ukur di HP).",13,MUTED,false,8);
            if(daily){
                JSONObject d=weather.getJSONObject("daily");
                JSONArray dates=d.getJSONArray("time");
                heading("Prakiraan 3 hari");
                for(int i=0;i<dates.length();i++){
                    LinearLayout r=card(WHITE);
                    label(r,dates.getString(i),15,TEAL,true,0);
                    label(r,Data.weatherName(d.getJSONArray("weather_code").getInt(i)),17,INK,true,4);
                    label(r,"Suhu "+d.getJSONArray("temperature_2m_min").optString(i)+"°–"+d.getJSONArray("temperature_2m_max").optString(i)+"°",14,MUTED,false,4);
                    label(r,"Peluang hujan tertinggi: "+d.getJSONArray("precipitation_probability_max").optString(i)+"%",14,MUTED,false,3);
                }
            }
        }catch(Exception e){error("Data cuaca tidak dapat dibaca. Coba perbarui kembali.");}
    }

    void quakeCard(Data.Quake q){
        LinearLayout c=card(WHITE);
        label(c,"MAGNITUDO / KEKUATAN GEMPA",13,TEAL,true,0);
        label(c,"M "+Data.num(q.mag),36,RED,true,3);
        label(c,q.region,18,INK,true,4);
        label(c,q.date+"\nKedalaman: "+q.depth,14,MUTED,false,5);
        label(c,"Potensi tsunami: "+q.potential+(q.felt.isEmpty()?"":"\nDirasakan: "+q.felt),15,INK,false,7);
        if(place.valid()&&Double.isFinite(q.distance(place)))label(c,"Jarak dari lokasi Anda: sekitar "+Data.num(q.distance(place))+" km.",14,MUTED,false,5);
        label(c,"Magnitudo menunjukkan kekuatan sumber gempa, bukan tingkat kerusakan. Sumber: BMKG.",13,MUTED,false,7);
        if(Double.isFinite(q.lat)&&Double.isFinite(q.lon))button(c,"Lihat lokasi gempa di peta",()->open("https://www.openstreetmap.org/?mlat="+q.lat+"&mlon="+q.lon+"#map=7/"+q.lat+"/"+q.lon),false);
    }

    void monitor(){
        LinearLayout intro=card(TEAL);
        label(intro,"PEMANTAUAN INFORMASI",13,Color.WHITE,true,0);
        label(intro,"Periksa cuaca dan aktivitas gempa dari sumber data yang tersedia.",16,Color.WHITE,false,5);
        button(intro,"Perbarui semua data",()->refresh(),false);
        heading("Cuaca dan prakiraan");
        weatherCard(true);
        heading("Peringatan cuaca dari BMKG");
        localAlerts();
        if(aErr.isEmpty())for(Data.Alert a:alerts)if(!a.local)alertCard(a);
        heading("Gempa besar terkini (M 5,0 ke atas)");
        if(!bErr.isEmpty())error(bErr);else if(big.isEmpty())error("Belum ada data gempa pada daftar ini.");else for(Data.Quake q:big)quakeCard(q);
        heading("Gempa yang dirasakan");
        if(!fErr.isEmpty())error(fErr);else if(felt.isEmpty())error("Belum ada data gempa dirasakan.");else for(Data.Quake q:felt)quakeCard(q);
        heading("Sumber informasi resmi");
        LinearLayout c=card(WHITE);
        button(c,"BNPB • informasi bencana",()->open("https://www.bnpb.go.id/"),false);
        button(c,"MAGMA • status gunung api",()->open("https://magma.esdm.go.id/"),false);
        button(c,"BPBD Jakarta • tinggi muka air",()->open("https://bpbd.jakarta.go.id/waterlevel"),false);
        button(c,"InaRISK • peta risiko",()->open("https://inarisk.bnpb.go.id/"),false);
    }

    void guides(){
        LinearLayout intro=card(TEAL);
        label(intro,"PANDUAN KESELAMATAN",13,Color.WHITE,true,0);
        label(intro,"Apa yang harus dilakukan saat bencana?",21,Color.WHITE,true,5);
        label(intro,"Pilih jenis bencana untuk membaca langkah sebelum, saat, dan sesudah kejadian.",15,Color.WHITE,false,5);
        heading("Pilih jenis bencana");
        for(String[] g:Content.GUIDES){
            LinearLayout c=card(WHITE);
            label(c,g[0],19,INK,true,0);
            label(c,g[1],14,MUTED,false,5);
            button(c,"Lihat langkah keselamatan",()->showGuide(g),false);
        }
        heading("Memahami status siaga");
        LinearLayout c=card(WHITE);
        label(c,"Status banjir / pintu air DKI Jakarta",17,INK,true,0);
        label(c,"SIAGA 1 — AWAS",16,RED,true,10);
        label(c,"Kondisi paling tinggi. Ikuti instruksi petugas dan segera evakuasi jika diperintahkan.",14,INK,false,3);
        label(c,"SIAGA 2 — SIAGA",16,ORANGE,true,10);
        label(c,"Ancaman meningkat. Siapkan barang penting dan rencana untuk berpindah ke tempat aman.",14,INK,false,3);
        label(c,"SIAGA 3 — WASPADA",16,MUTED,true,10);
        label(c,"Pantau perubahan kondisi dan informasi dari petugas.",14,INK,false,3);
        label(c,"SIAGA 4 — NORMAL",16,TEAL,true,10);
        label(c,"Kondisi normal menurut pemantauan pos terkait. Tetap ikuti informasi resmi.",14,INK,false,3);
        label(c,"Catatan: ambang tinggi air berbeda pada setiap pos. Status ini khusus konteks pemantauan banjir DKI, bukan status semua bencana.",13,MUTED,false,10);
        LinearLayout v=card(WHITE);
        label(v,"Status gunung api / PVMBG",17,INK,true,0);
        label(v,"LEVEL IV — AWAS\nLEVEL III — SIAGA\nLEVEL II — WASPADA\nLEVEL I — NORMAL",16,INK,false,8);
        label(v,"Ikuti zona larangan dan rekomendasi resmi PVMBG. Jangan mendekati area yang ditutup.",14,MUTED,false,5);
        heading("Checklist tas siaga keluarga");
        LinearLayout kit=card(WHITE);
        label(kit,"Centang barang yang sudah tersedia. Pilihan tersimpan di HP ini.",14,MUTED,false,0);
        for(int i=0;i<Content.KIT.length;i++){
            final int k=i;
            CheckBox b=new CheckBox(this);
            b.setText(Content.KIT[i]);b.setTextSize(16);b.setTextColor(INK);b.setMinHeight(dp(50));
            b.setPadding(dp(4),dp(5),dp(4),dp(5));
            b.setChecked(Data.prefs(this).getBoolean("kit"+i,false));
            b.setOnCheckedChangeListener((view,on)->Data.prefs(this).edit().putBoolean("kit"+k,on).apply());
            add(kit,b,3);
        }
        LinearLayout sos=card(SOFT_RED);
        label(sos,"DALAM KEADAAN DARURAT",13,RED,true,0);
        label(sos,"Utamakan keselamatan. Hubungi petugas setelah berada di tempat aman.",15,INK,false,5);
        dangerButton(sos,"Buka dialer 112",()->dial("112"));
        button(sos,"Lihat semua nomor petugas",()->goMore(1),false);
        button(sos,"Panduan resmi BMKG",()->open("https://www.bmkg.go.id/gempabumi/mitigasi/edukasi-gempabumi-tsunami"),false);
    }
    void showGuide(String[] g){
        String message="APA ITU?\n"+g[1]+"\n\nSEBELUM TERJADI\n"+g[2]+"\n\nSAAT TERJADI\n"+g[3]+"\n\nSESUDAH TERJADI\n"+g[4];
        ScrollView sv=new ScrollView(this);
        TextView detail=text(message,16,INK,false);
        detail.setLineSpacing(dp(7),1.05f);
        detail.setPadding(dp(20),dp(16),dp(20),dp(16));
        sv.addView(detail);
        new AlertDialog.Builder(this).setTitle(g[0]).setView(sv).setPositiveButton("Saya mengerti",null).show();
    }

    void dial(String number){try{startActivity(new Intent(Intent.ACTION_DIAL,Uri.parse("tel:"+number.replace(" ",""))));}catch(Exception e){toast("Aplikasi telepon tidak tersedia");}}
    void contactCard(String name,String number,String detail,String dialNumber,boolean primary){
        LinearLayout c=card(WHITE);
        label(c,name,18,INK,true,0);
        label(c,number,30,primary?TEAL:INK,true,4);
        label(c,detail,15,MUTED,false,5);
        if(primary)dangerButton(c,"Buka dialer "+number,()->dial(dialNumber));
        else button(c,"Buka aplikasi telepon",()->dial(dialNumber),false);
    }

    void contacts(){
        button(body,"← Kembali ke menu lainnya",()->goMore(0),false);
        heading("Nomor bantuan darurat");
        LinearLayout intro=card(SOFT_RED);
        label(intro,"JIKA ADA BAHAYA LANGSUNG",13,RED,true,0);
        label(intro,"Segera cari tempat aman.",22,INK,true,5);
        label(intro,"Saat menghubungi petugas, sebutkan alamat, patokan lokasi, jenis kejadian, dan jumlah orang yang membutuhkan bantuan.",15,INK,false,7);
        dangerButton(intro,"Buka dialer 112",()->dial("112"));
        contactCard("Nomor darurat terpadu","112","Pusat panggilan darurat pemerintah daerah. Ketersediaan layanan berbeda di setiap wilayah.","112",true);
        contactCard("Pemadam kebakaran (Damkar)","113","Untuk kebakaran dan kebutuhan penyelamatan. Jika tidak tersambung, gunakan 112 di wilayah yang mendukung.","113",false);
        contactCard("Basarnas / SAR","115","Untuk pencarian dan pertolongan dalam keadaan darurat.","115",false);
        contactCard("Ambulans / bantuan medis","119","Untuk bantuan medis darurat dan kebutuhan ambulans.","119",false);
        contactCard("Kepolisian","110","Untuk gangguan keamanan dan keadaan yang membutuhkan bantuan polisi.","110",false);
        contactCard("BNPB / Pusdalops","117","Nomor yang tercantum pada Buku Saku BNPB. Akses dapat berbeda menurut wilayah.","117",false);
        heading("Kontak khusus DKI Jakarta");
        contactCard("Damkar DKI Jakarta","021 6344579","Call center Dinas Penanggulangan Kebakaran dan Penyelamatan DKI Jakarta.","0216344579",false);
        LinearLayout sources=card(WHITE);
        label(sources,"Situs resmi layanan",17,INK,true,0);
        button(sources,"Jakarta Siaga 112",()->open("https://js112-bpbd.jakarta.go.id/web/"),false);
        button(sources,"Kontak Damkar Jakarta",()->open("https://pemadam.jakarta.go.id/id/kontak"),false);
        button(sources,"Kontak Basarnas",()->open("https://basarnas.go.id/p/hubungi-kami"),false);
        button(sources,"BNPB",()->open("https://www.bnpb.go.id/"),false);
        LinearLayout note=card(Color.parseColor("#F3E8DE"));
        label(note,"Penting",15,ORANGE,true,0);
        label(note,"Nomor 112 belum tersedia di semua daerah. Tombol hanya membuka aplikasi telepon; panggilan baru dilakukan jika Anda menekan tombol panggil. Gunakan nomor darurat hanya untuk keadaan darurat.",14,INK,false,5);
    }

    void history(){
        heading("Bencana besar di Indonesia");
        label(body,"Beberapa contoh peristiwa besar yang pernah terjadi. Angka magnitudo menunjukkan kekuatan gempa, bukan jumlah kerusakan.",14,MUTED,false,5);
        for(String[] h:Content.HISTORY){
            LinearLayout c=card(WHITE);
            label(c,h[0],13,TEAL,true,0);
            label(c,h[1],19,INK,true,5);
            label(c,h[2],25,RED,true,5);
            label(c,h[3],15,INK,false,6);
            button(c,"Baca sumber informasi",()->open(h[4]),false);
        }
        button(body,"Buka situs BNPB",()->open("https://www.bnpb.go.id/"),true);
    }

    void more(){
        heading("Layanan lainnya");
        label(body,"Pilih layanan yang ingin Anda buka.",15,MUTED,false,5);
        LinearLayout emergency=card(SOFT_RED);
        label(emergency,"BANTUAN DARURAT",13,RED,true,0);
        label(emergency,"Nomor petugas mudah ditemukan di sini.",16,INK,false,5);
        dangerButton(emergency,"Buka dialer 112",()->dial("112"));
        LinearLayout contactsMenu=card(WHITE);
        label(contactsMenu,"Nomor bantuan dan petugas",19,INK,true,0);
        label(contactsMenu,"Basarnas, Damkar, ambulans, polisi, BNPB, dan layanan darurat.",14,MUTED,false,5);
        button(contactsMenu,"Buka daftar nomor petugas",()->goMore(1),true);
        LinearLayout settingsMenu=card(WHITE);
        label(settingsMenu,"Lokasi dan pemberitahuan",19,INK,true,0);
        label(settingsMenu,"Atur lokasi, aktifkan pemberitahuan, dan cek izin aplikasi.",14,MUTED,false,5);
        button(settingsMenu,"Buka pengaturan",()->goMore(2),false);
        LinearLayout note=card(WHITE);
        label(note,"Tips penggunaan",16,INK,true,0);
        label(note,"1. Atur lokasi terlebih dahulu.\n2. Izinkan pemberitahuan.\n3. Baca panduan keselamatan bersama keluarga.\n4. Simpan nomor petugas setempat.",14,MUTED,false,6);
    }
    void navTo(int destination){tab=destination;if(destination==4)morePage=0;render();scroll.scrollTo(0,0);}
    void goMore(int page){tab=4;morePage=page;render();scroll.scrollTo(0,0);}

    boolean sameLocation(Data.Place p){Data.Place stored=Data.place(this);return stored.valid()&&p.valid()&&stored.lat==p.lat&&stored.lon==p.lon;}
    void settings(){
        button(body,"← Kembali ke menu lainnya",()->goMore(0),false);
        heading("Lokasi pemantauan");
        LinearLayout c=card(WHITE);
        label(c,"Lokasi saat ini",13,TEAL,true,0);
        label(c,place.name,20,INK,true,5);
        label(c,"Lokasi GPS hanya diambil saat Anda memintanya. Aplikasi menyimpan lokasi terakhir untuk memeriksa cuaca dan peringatan.",14,MUTED,false,6);
        button(c,"Gunakan lokasi HP saya",()->gps(),true);
        button(c,"Pilih kota",()->city(),false);
        button(c,"Masukkan koordinat sendiri",()->manual(),false);
        button(c,"Hapus lokasi tersimpan",()->{Data.prefs(this).edit().remove("place").remove("lat").remove("lon").apply();setPlace(Data.place(this));},false);
        heading("Pemberitahuan bencana");
        LinearLayout n=card(WHITE);
        Switch sw=new Switch(this);
        sw.setText("Aktifkan pemberitahuan");sw.setTextSize(16);sw.setTextColor(INK);sw.setMinHeight(dp(52));
        sw.setChecked(Data.prefs(this).getBoolean("monitor",false));
        add(n,sw,0);
        sw.setOnCheckedChangeListener((v,on)->{Data.prefs(this).edit().putBoolean("monitor",on).apply();if(on){Monitor.schedule(this);askNotifications();refresh();}else Monitor.cancel(this);});
        label(n,"Jika aktif, aplikasi memeriksa gempa M 5+ dalam radius 150 km dan peringatan cuaca BMKG yang mencakup lokasi tersimpan.",14,MUTED,false,8);
        label(n,"Saat aplikasi terbuka: sekitar 1 menit sekali. Saat di latar belakang: dijadwalkan minimal 15 menit dan dapat tertunda oleh Android. Pemberitahuan tidak dijamin datang seketika.",14,ORANGE,false,8);
        button(n,"Izinkan pemberitahuan di HP",()->askNotifications(),false);
        button(n,"Kirim pemberitahuan percobaan",()->{if(Monitor.permitted(this))Monitor.send(this,"test","SIMULASI • Siaga Nusantara","Ini hanya uji pemberitahuan. Tidak ada kejadian bencana yang dinyatakan oleh pesan ini.");else askNotifications();},true);
        heading("Tentang aplikasi");
        LinearLayout a=card(WHITE);
        label(a,"Siaga Nusantara • versi 1.1",18,INK,true,0);
        label(a,"Aplikasi edukasi dan pemantauan informasi. Bukan pengganti sistem peringatan dini pemerintah. Aplikasi tidak memprediksi gempa dan tidak menjamin pemberitahuan tepat waktu.",14,INK,false,6);
        button(a,"Data BMKG",()->open("https://data.bmkg.go.id/"),false);
        button(a,"Open-Meteo",()->open("https://open-meteo.com/"),false);
        button(a,"BNPB",()->open("https://www.bnpb.go.id/"),false);
        button(a,"BPBD Jakarta",()->open("https://bpbd.jakarta.go.id/waterlevel"),false);
    }

    void askNotifications(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},2);else if(!Monitor.permitted(this)){Intent i=new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());startActivity(i);}else toast("Notifikasi diizinkan");}
    void setPlace(Data.Place p){place=p;Data.save(this,p);weather=null;alerts=new ArrayList<>();aErr="Memuat ulang peringatan untuk lokasi baru";wErr="Memuat ulang cuaca";render();refresh();}
    void city(){String[] names={"Jakarta","Bandung","Yogyakarta","Surabaya","Semarang","Denpasar","Medan","Banda Aceh","Padang","Palembang","Makassar","Palu","Kupang","Jayapura"};double[][] coords={{-6.1754,106.8272},{-6.9175,107.6191},{-7.7971,110.3705},{-7.2575,112.7521},{-6.9667,110.4167},{-8.65,115.2167},{3.5952,98.6722},{5.5483,95.3238},{-0.9471,100.4172},{-2.9761,104.7754},{-5.1477,119.4327},{-0.9003,119.8779},{-10.1772,123.6070},{-2.5337,140.7181}};new AlertDialog.Builder(this).setTitle("Pusat kota (perkiraan)").setItems(names,(d,i)->setPlace(new Data.Place(names[i]+" • pusat kota",coords[i][0],coords[i][1]))).show();}
    void manual(){LinearLayout l=column();l.setPadding(dp(24),dp(10),dp(24),dp(8));EditText name=new EditText(this);name.setTextSize(16);name.setMinHeight(dp(52));name.setHint("Nama lokasi");add(l,name,0);EditText lat=new EditText(this);lat.setTextSize(16);lat.setMinHeight(dp(52));lat.setHint("Lintang, contoh -6.1754");lat.setInputType(8192|4096|2);add(l,lat,6);EditText lon=new EditText(this);lon.setTextSize(16);lon.setMinHeight(dp(52));lon.setHint("Bujur, contoh 106.8272");lon.setInputType(8192|4096|2);add(l,lon,6);AlertDialog d=new AlertDialog.Builder(this).setTitle("Koordinat lokasi").setView(l).setNegativeButton("Batal",null).setPositiveButton("Simpan",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(b->{try{Data.Place p=new Data.Place(name.getText().toString().trim().isEmpty()?"Lokasi manual":name.getText().toString().trim(),Double.parseDouble(lat.getText().toString().replace(',','.')),Double.parseDouble(lon.getText().toString().replace(',','.')));if(!p.valid())throw new Exception();setPlace(p);d.dismiss();}catch(Exception e){toast("Koordinat tidak valid");}}));d.show();}
    void gps(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},1);return;}LocationManager lm=getSystemService(LocationManager.class);try{String provider=lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)?LocationManager.NETWORK_PROVIDER:LocationManager.GPS_PROVIDER;if(!lm.isProviderEnabled(provider)){toast("Aktifkan layanan lokasi dahulu");return;}toast("Mengambil lokasi…");if(Build.VERSION.SDK_INT>=30){android.os.CancellationSignal signal=new android.os.CancellationSignal();timer.postDelayed(signal::cancel,20000);lm.getCurrentLocation(provider,signal,getMainExecutor(),loc->{if(!isDestroyed()){if(loc==null)toast("GPS belum tersedia; pilih kota atau koordinat manual");else useLocation(loc);}});}else{LocationListener listener=new LocationListener(){public void onLocationChanged(Location loc){lm.removeUpdates(this);if(!isDestroyed())useLocation(loc);}public void onStatusChanged(String p,int s,Bundle b){}public void onProviderEnabled(String p){}public void onProviderDisabled(String p){}};lm.requestSingleUpdate(provider,listener,Looper.getMainLooper());timer.postDelayed(()->{lm.removeUpdates(listener);},20000);}}catch(Exception e){toast("Lokasi tidak tersedia. Pilih kota atau koordinat manual.");}}
    void useLocation(Location l){setPlace(new Data.Place("Lokasi GPS • akurasi ±"+Math.round(l.getAccuracy())+" m",l.getLatitude(),l.getLongitude()));}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)gps();else toast("Izin lokasi ditolak; gunakan lokasi manual");}else if(r==2){toast(Monitor.permitted(this)?"Notifikasi diizinkan":"Notifikasi belum diizinkan");}}
}
