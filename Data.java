package id.siaga.nusantara;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.io.*;
import java.net.*;
import java.time.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

final class Data {
    static final String BMKG="https://data.bmkg.go.id/DataMKG/TEWS/";
    static final String CAP="https://www.bmkg.go.id/alerts/nowcast/id";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("siaga",0);}
    static final class Place {
        final String name; final double lat,lon;
        Place(String n,double a,double o){name=n;lat=a;lon=o;}
        boolean valid(){return Double.isFinite(lat)&&Double.isFinite(lon)&&lat>=-90&&lat<=90&&lon>=-180&&lon<=180;}
    }
    static Place place(Context c){SharedPreferences p=prefs(c);try{return new Place(p.getString("place","Belum dipilih"),Double.parseDouble(p.getString("lat","NaN")),Double.parseDouble(p.getString("lon","NaN")));}catch(Exception e){return new Place("Belum dipilih",Double.NaN,Double.NaN);}}
    static void save(Context c,Place p){prefs(c).edit().putString("place",p.name).putString("lat",String.valueOf(p.lat)).putString("lon",String.valueOf(p.lon)).apply();}
    static String get(String url)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(12000);c.setRequestProperty("User-Agent","SiagaNusantara/1.0 (student project)");
        try{if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>6000000)throw new IOException("Respons terlalu besar");}return out.toString("UTF-8");}}finally{c.disconnect();}
    }
    static final class Quake {
        String id, date, region, potential, felt, depth; double mag,lat,lon;
        Quake(JSONObject j){id=j.optString("DateTime");date=j.optString("Tanggal")+" • "+j.optString("Jam");region=j.optString("Wilayah");potential=j.optString("Potensi");felt=j.optString("Dirasakan");depth=j.optString("Kedalaman");mag=j.optDouble("Magnitude",Double.NaN);String[] xy=j.optString("Coordinates").split(",");lat=lon=Double.NaN;try{lat=Double.parseDouble(xy[0]);lon=Double.parseDouble(xy[1]);}catch(Exception ignored){}}
        double distance(Place p){double a=Math.toRadians(lat-p.lat),b=Math.toRadians(lon-p.lon);double h=Math.pow(Math.sin(a/2),2)+Math.cos(Math.toRadians(p.lat))*Math.cos(Math.toRadians(lat))*Math.pow(Math.sin(b/2),2);return 6371*2*Math.asin(Math.sqrt(Math.min(1,h)));}
        boolean recent(){try{long age=Duration.between(Instant.parse(id),Instant.now()).getSeconds();return age>=-120&&age<=3600;}catch(Exception e){return false;}}
    }
    static List<Quake> quakes(String file)throws Exception{Object obj=new JSONObject(get(BMKG+file)).getJSONObject("Infogempa").get("gempa");List<Quake> list=new ArrayList<>();if(obj instanceof JSONArray){JSONArray a=(JSONArray)obj;for(int i=0;i<a.length();i++)list.add(new Quake(a.getJSONObject(i)));}else if(obj instanceof JSONObject)list.add(new Quake((JSONObject)obj));return list;}
    static JSONObject weather(Place p)throws Exception{return new JSONObject(get("https://api.open-meteo.com/v1/forecast?latitude="+p.lat+"&longitude="+p.lon+"&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=3"));}
    static String weatherName(int n){if(n<0)return "Tidak diketahui";if(n==0)return "Cerah";if(n<=3)return "Berawan";if(n==45||n==48)return "Berkabut";if(n>=51&&n<=57)return "Gerimis";if(n>=61&&n<=67)return "Hujan";if(n>=71&&n<=77)return "Salju";if(n>=80&&n<=82)return "Hujan lokal";if(n>=85&&n<=86)return "Hujan salju";if(n>=95)return "Badai petir";return "Tidak diketahui";}
    static Document xml(String s)throws Exception{DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setExpandEntityReferences(false);return f.newDocumentBuilder().parse(new ByteArrayInputStream(s.getBytes("UTF-8")));}
    static NodeList nodes(Element e,String tag){NodeList n=e.getElementsByTagNameNS("*",tag);return n.getLength()==0?e.getElementsByTagName(tag):n;}
    static String val(Element e,String t){NodeList n=nodes(e,t);return n.getLength()==0?"":n.item(0).getTextContent().trim();}
    static final class Alert {String id,title,desc,expires,area,severity;boolean local;}
    static boolean polygon(String raw,Place p){try{String[] pts=raw.trim().split("\\s+");if(pts.length<3)return false;boolean inside=false;for(int i=0,j=pts.length-1;i<pts.length;j=i++){String[] u=pts[i].split(","),v=pts[j].split(",");double yi=Double.parseDouble(u[0]),xi=Double.parseDouble(u[1]),yj=Double.parseDouble(v[0]),xj=Double.parseDouble(v[1]);if((yi>p.lat)!=(yj>p.lat)&&p.lon<(xj-xi)*(p.lat-yi)/(yj-yi)+xi)inside=!inside;}return inside;}catch(Exception e){return false;}}
    static List<Alert> alerts(Place p)throws Exception{
        Element root=xml(get(CAP)).getDocumentElement();if(!"rss".equalsIgnoreCase(root.getLocalName())&&!"rss".equalsIgnoreCase(root.getNodeName()))throw new IOException("Format RSS tidak sesuai");
        NodeList items=nodes(root,"item");List<Alert> result=new ArrayList<>();int failed=0;
        for(int i=0;i<items.getLength();i++){Element item=(Element)items.item(i);try{URI uri=URI.create(CAP+"/").resolve(val(item,"link"));if(!"https".equals(uri.getScheme())||!"www.bmkg.go.id".equalsIgnoreCase(uri.getHost())||!uri.getPath().startsWith("/alerts/nowcast/"))throw new IOException("Link CAP tidak valid");Element cap=xml(get(uri.toString())).getDocumentElement();String status=val(cap,"status");String type=val(cap,"msgType");if(!"Actual".equalsIgnoreCase(status)||"Cancel".equalsIgnoreCase(type)||"Ack".equalsIgnoreCase(type)||"Error".equalsIgnoreCase(type))continue;NodeList infos=nodes(cap,"info");for(int k=0;k<infos.getLength();k++){Element info=(Element)infos.item(k);String lang=val(info,"language");if(!lang.isEmpty()&&!lang.toLowerCase(Locale.ROOT).startsWith("id"))continue;Alert a=new Alert();a.id=val(cap,"identifier")+"/"+k;a.title=val(info,"headline");if(a.title.isEmpty())a.title=val(info,"event");a.desc=val(info,"description");a.expires=val(info,"expires");a.severity=val(info,"severity");Instant now=Instant.now();if(!Instant.parse(a.expires).isAfter(now))continue;String effective=val(info,"effective");if(!effective.isEmpty()&&Instant.parse(effective).isAfter(now))continue;NodeList areas=nodes(info,"area");StringBuilder area=new StringBuilder();for(int q=0;q<areas.getLength();q++){Element ar=(Element)areas.item(q);if(area.length()>0)area.append("; ");area.append(val(ar,"areaDesc"));NodeList polys=nodes(ar,"polygon");for(int z=0;z<polys.getLength();z++)if(p.valid()&&polygon(polys.item(z).getTextContent(),p))a.local=true;}a.area=area.toString();result.add(a);}}catch(Exception e){failed++;}}
        if(failed>0)throw new IOException("Sebagian detail CAP tidak dapat dibaca ("+failed+")");return result;
    }
    static String num(double v){return Double.isFinite(v)?String.format(Locale.US,"%.1f",v):"—";}
}
