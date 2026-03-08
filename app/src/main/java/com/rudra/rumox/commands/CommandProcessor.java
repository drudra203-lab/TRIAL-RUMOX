package com.rudra.rumox.commands;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.provider.Settings;
import java.text.SimpleDateFormat;
import java.util.*;

public class CommandProcessor {
    public interface Callback {
        void speak(String text);
        void updateStatus(String text);
        void addLog(String text);
    }

    private final Context ctx;
    private final Callback cb;

    private static final Map<String, String> APP_MAP = new LinkedHashMap<>();
    static {
        APP_MAP.put("whatsapp", "com.whatsapp");
        APP_MAP.put("whats app", "com.whatsapp");
        APP_MAP.put("instagram", "com.instagram.android");
        APP_MAP.put("insta", "com.instagram.android");
        APP_MAP.put("youtube", "com.google.android.youtube");
        APP_MAP.put("spotify", "com.spotify.music");
        APP_MAP.put("snapchat", "com.snapchat.android");
        APP_MAP.put("snap", "com.snapchat.android");
        APP_MAP.put("telegram", "org.telegram.messenger");
        APP_MAP.put("facebook", "com.facebook.katana");
        APP_MAP.put("twitter", "com.twitter.android");
        APP_MAP.put("gmail", "com.google.android.gm");
        APP_MAP.put("chrome", "com.android.chrome");
        APP_MAP.put("maps", "com.google.android.apps.maps");
        APP_MAP.put("calculator", "com.google.android.calculator");
        APP_MAP.put("calc", "com.google.android.calculator");
        APP_MAP.put("netflix", "com.netflix.mediaclient");
        APP_MAP.put("zoom", "us.zoom.videomeetings");
        APP_MAP.put("linkedin", "com.linkedin.android");
        APP_MAP.put("claude", "com.anthropic.claude");
        APP_MAP.put("chatgpt", "com.openai.chatgpt");
        APP_MAP.put("chat gpt", "com.openai.chatgpt");
        APP_MAP.put("play store", "com.android.vending");
        APP_MAP.put("clock", "com.google.android.deskclock");
        APP_MAP.put("contacts", "com.google.android.contacts");
        APP_MAP.put("files", "com.google.android.documentsui");
        APP_MAP.put("phone", "com.google.android.dialer");
    }

    private static final String[] WITTY = {
        "On it! 🚀", "Right away, boss!", "Consider it done! ✅",
        "Your wish is my command!", "Executing! ⚡", "Say no more! 😎"
    };

    public CommandProcessor(Context ctx, Callback cb) { this.ctx = ctx; this.cb = cb; }

    public void process(String raw) {
        if (raw == null || raw.trim().isEmpty()) { cb.speak("Didn't catch that, boss!"); return; }
        String cmd = " " + raw.toLowerCase().trim() + " ";
        cb.updateStatus("Heard: " + raw);

        if (cmd.matches(".*(hello|hi rumox|hey rumox|wassup|what.s up|good morning|good evening).*")) {
            String[] g = {"Hello boss! RUMOX online! 😎","Hey boss! All systems go! What do you need?","Hi boss! Your AI is ready! 🤖"};
            cb.speak(g[(int)(Math.random()*g.length)]); return;
        }
        if (cmd.contains("how are you")) { cb.speak("Running at 100% boss! 💪"); return; }
        if (cmd.contains("who are you") || cmd.contains("what are you")) { cb.speak("I am RUMOX, your personal AI assistant built for Rudra boss! 😎"); return; }
        if (cmd.matches(".*(joke|funny|make me laugh).*")) {
            String[] j = {"Why do programmers prefer dark mode? Light attracts bugs! 😄","I'd tell an AI joke but still processing it! 🤖"};
            cb.speak(j[(int)(Math.random()*j.length)]); return;
        }
        if (cmd.matches(".*(what.*time|current time|time now|time is it).*")) {
            String t = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
            cb.speak("It's "+t+", boss!"); cb.updateStatus("🕐 "+t); return;
        }
        if (cmd.matches(".*(what.*date|today.*date|what.*day|today is).*")) {
            String d = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(new Date());
            cb.speak("Today is "+d+", boss!"); cb.updateStatus("📅 "+d); return;
        }
        if (cmd.matches(".*(answer|pick up|pick the call|accept call|attend).*")) {
            cb.speak("Answering the call now! ✅"); cb.updateStatus("📞 Answering...");
            ctx.sendBroadcast(new Intent("com.rudra.rumox.ANSWER_CALL")); return;
        }
        if (cmd.matches(".*(reject|hang up|decline call|end call|cancel call).*")) {
            cb.speak("Rejecting the call! ✅"); cb.updateStatus("📵 Rejected");
            ctx.sendBroadcast(new Intent("com.rudra.rumox.REJECT_CALL")); return;
        }
        if (cmd.matches(".*(call |ring |dial ).*")) { handleCall(cmd, raw); return; }
        if (cmd.matches(".*(send.*message|whatsapp message|message to|text to).*")) { handleMessage(cmd); return; }
        if (cmd.matches(".*(play |spotify|listen to|play music).*")) { handleMusic(cmd); return; }
        if (cmd.matches(".*(search|google|look up|find me).*")) { handleSearch(cmd); return; }
        if (cmd.matches(".*(camera|take photo|take picture|selfie|click photo).*")) { openCamera(); return; }
        if (cmd.matches(".*(gallery|my photos|my pictures).*")) { openGallery(); return; }
        if (cmd.matches(".*(setting|settings).*")) { openSettings(); return; }
        if (cmd.matches(".*(open |launch |start |go to ).*")) { handleOpen(cmd); return; }
        if (cmd.matches(".*(note down|take.*note|remember this|write down).*")) {
            String n = cmd.replaceAll(".*(note down|take.*?note|remember this|write down)","").trim();
            cb.speak("Noted boss! "+n); cb.updateStatus("📝 "+n); return;
        }
        cb.speak("I heard: "+raw+". Try open, call, search, play, or ask me the time!");
    }

    private void handleCall(String cmd, String raw) {
        String name = cmd.replaceAll(".*?(call |ring |dial )(to )?","").replaceAll("(please|now|quickly)","").trim();
        if (name.isEmpty()) { cb.speak("Who should I call boss?"); return; }
        List<String[]> contacts = findContacts(name);
        if (contacts.isEmpty()) { cb.speak("I couldn't find "+name+" in your contacts boss."); return; }
        if (contacts.size() == 1) {
            String cName = contacts.get(0)[0], cNum = contacts.get(0)[1];
            cb.speak("Calling "+cName+" now ❤️"); cb.updateStatus("📞 Calling "+cName+"...");
            Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:"+cNum));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try { ctx.startActivity(i); } catch(Exception e){ cb.speak("Grant Call Phone permission boss!"); }
        } else {
            StringBuilder sb = new StringBuilder("Found multiple contacts. ");
            for(int i=0;i<Math.min(3,contacts.size());i++) sb.append(contacts.get(i)[0]).append(", ");
            sb.append("Which one boss?"); cb.speak(sb.toString());
        }
    }

    private List<String[]> findContacts(String name) {
        List<String[]> res = new ArrayList<>();
        try {
            Cursor c = ctx.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" LIKE ?",
                new String[]{"%"+name+"%"}, null);
            if(c!=null){while(c.moveToNext())res.add(new String[]{c.getString(0),c.getString(1)});c.close();}
        } catch(Exception e){ e.printStackTrace(); }
        return res;
    }

    private void handleOpen(String cmd) {
        String app = cmd.replaceAll(".*(open |launch |start |go to )","").trim();
        if(app.isEmpty()){cb.speak("Which app boss?");return;}
        if(app.contains("camera")||app.contains("cam")){openCamera();return;}
        if(app.contains("gallery")||app.contains("photo")){openGallery();return;}
        if(app.contains("setting")){openSettings();return;}
        String pkg = null;
        for(Map.Entry<String,String> e:APP_MAP.entrySet())
            if((" "+app+" ").contains(e.getKey())||app.contains(e.getKey())){pkg=e.getValue();break;}
        if(pkg==null) pkg=findInstalledApp(app);
        if(pkg!=null&&!pkg.isEmpty()) launchApp(pkg,app);
        else { cb.speak("Couldn't find "+app+" boss. Want me to search Play Store?"); cb.updateStatus("❌ Not found: "+app); }
    }

    private void launchApp(String pkg, String name) {
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
            if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(i);
                cb.speak(witty()+" Opening "+name+"! 😎");cb.updateStatus("📱 Opening "+name+"...");}
            else cb.speak(name+" is not installed boss.");
        } catch(Exception e){cb.speak("Couldn't open "+name+" boss.");}
    }

    private String findInstalledApp(String name) {
        PackageManager pm=ctx.getPackageManager();
        Intent intent=new Intent(Intent.ACTION_MAIN);intent.addCategory(Intent.CATEGORY_LAUNCHER);
        for(ResolveInfo r:pm.queryIntentActivities(intent,0)){
            String l=r.loadLabel(pm).toString().toLowerCase();
            if(l.contains(name)||name.contains(l)) return r.activityInfo.packageName;
        }
        return null;
    }

    private void handleMessage(String cmd) {
        boolean wa = cmd.contains("whatsapp")||cmd.contains("whats app");
        if(wa){cb.speak("Opening WhatsApp! 💬");launchApp("com.whatsapp","WhatsApp");}
        else{cb.speak("Opening messages! 💬");
            try{Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_DEFAULT);
                i.setType("vnd.android-dir/mms-sms");i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(i);}
            catch(Exception e){launchApp("com.google.android.apps.messaging","Messages");}
        }
    }

    private void handleMusic(String cmd) {
        String song=cmd.replaceAll(".*(play|listen to)\\s+","").replaceAll("(on spotify|on music|music|spotify|song)","").trim();
        cb.speak("Playing "+(song.isEmpty()?"music":song)+" on Spotify! 🎵");cb.updateStatus("🎵 "+(song.isEmpty()?"music":song));
        try{Intent i=song.isEmpty()?ctx.getPackageManager().getLaunchIntentForPackage("com.spotify.music")
            :new Intent(Intent.ACTION_VIEW,Uri.parse("spotify:search:"+Uri.encode(song)));
            if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(i);}
            else cb.speak("Spotify not installed boss.");
        }catch(Exception e){cb.speak("Couldn't open Spotify boss.");}
    }

    private void handleSearch(String cmd) {
        String q=cmd.replaceAll(".*(search google for|search for|google for|search|google|look up|find me)\\s+","").trim();
        if(q.isEmpty()){cb.speak("What should I search boss?");return;}
        cb.speak("Searching "+q+" on Google! 🔍");cb.updateStatus("🔍 "+q);
        Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+Uri.encode(q)));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try{ctx.startActivity(i);}catch(Exception e){cb.speak("Couldn't open browser boss.");}
    }

    private void openCamera(){
        try{Intent i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(i);
            cb.speak("Camera open! Say cheese boss! 📸");cb.updateStatus("📷 Camera");}
        catch(Exception e){cb.speak("Couldn't open camera boss.");}
    }
    private void openGallery(){
        try{Intent i=new Intent(Intent.ACTION_VIEW);i.setType("image/*");i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(i);
            cb.speak("Gallery open boss! 🖼️");cb.updateStatus("🖼️ Gallery");}
        catch(Exception e){cb.speak("Couldn't open gallery boss.");}
    }
    private void openSettings(){
        try{Intent i=new Intent(Settings.ACTION_SETTINGS);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(i);
            cb.speak("Settings open boss! ⚙️");cb.updateStatus("⚙️ Settings");}
        catch(Exception e){cb.speak("Couldn't open settings boss.");}
    }
    private String witty(){return WITTY[(int)(Math.random()*WITTY.length)];}
}
