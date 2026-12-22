package com.sentongoharuna.callserver;
import java.util.*;
import org.json.*;
import java.io.ByteArrayOutputStream;

/** One in-order transfer per phone. Bytes are never part of a participant's agenda. */
final class Files83 {
    interface Storage {
        void saveFile(String id,byte[] bytes)throws Exception;
        byte[] readFile(String id)throws Exception;
        void deleteFile(String id);
    }
    Storage disk;
    private static final int CHUNK=12288;
    private static final class Transfer {
        String id,plan,name,format;
        int size;
        long until;
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
    }
    private final Map<String,Transfer> uploads=new HashMap<>();
    private static void check(boolean ok){if(!ok)throw new IllegalArgumentException("Check the attachment and try again");}
    void clear(String who){uploads.remove(who);}
    void clean(long now){uploads.values().removeIf(t->t.until<now);}
    void discard(String key){if(disk!=null)disk.deleteFile(key);}
    JSONObject transfer(JSONObject p,JSONObject m,String who,long now)throws Exception{
        String plan=p.getString("id"),op=m.optString("op"),key=m.optString("item");
        JSONObject result=new JSONObject().put("type","plan80").put("id",plan).put("op","part83");
        check(disk!=null);clean(now);
        if(op.equals("read83")){
            JSONObject doc=Work83.find(p.optJSONArray("files83"),key);
            byte[] bytes=disk.readFile(key);check(bytes.length==doc.getInt("size"));
            return result.put("item",key).put("bytes",Base64.getEncoder().encodeToString(bytes));
        }
        if(op.equals("begin83")){
            check(uploads.size()<8 && Work83.array(p,"files83").length()<8);
            Transfer t=new Transfer();t.id=Meetings79.uuid();t.plan=plan;t.size=m.optInt("size");
            t.name=m.optString("name").trim();t.format=m.optString("format");
            check(t.size>0 && t.size<=Work83.LIMIT && t.name.length()<=90 && !t.name.isEmpty()
                && !t.name.matches("(?s).*[\\p{Cntrl}/\\\\].*") && t.format.matches("application/pdf|image/jpeg|image/png|text/plain|application/octet-stream"));
            t.until=now+120000;uploads.put(who,t);
            return result.put("item",t.id).put("next",0);
        }
        Transfer t=uploads.get(who);check(t!=null && t.plan.equals(plan) && t.id.equals(key) && t.bytes.size()==m.optInt("offset",-1));
        byte[] piece=Base64.getDecoder().decode(m.optString("bytes"));
        check(piece.length==Math.min(t.size-t.bytes.size(),CHUNK));
        t.bytes.write(piece);t.until=now+120000;
        if(t.bytes.size()<t.size)return result.put("item",key).put("next",t.bytes.size());
        uploads.remove(who);JSONArray docs=Work83.array(p,"files83");check(docs.length()<8);
        docs.put(new JSONObject().put("name",t.name).put("format",t.format).put("size",t.size)
            .put("by",who).put("key",key).put("saved",now));
        disk.saveFile(key,t.bytes.toByteArray());return null;
    }
    String remove(JSONObject p,String key,String who)throws Exception{
        JSONArray docs=Work83.array(p,"files83");JSONObject f=Work83.find(docs,key);
        check(f.getString("by").equals(who) || who.equals(p.getString("owner")));
        for(int i=0;i<docs.length();i++)if(docs.getJSONObject(i)==f){docs.remove(i);break;}
        return key;
    }
}
