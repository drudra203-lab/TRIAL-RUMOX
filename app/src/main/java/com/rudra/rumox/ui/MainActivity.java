package com.rudra.rumox.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ToggleButton;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.rudra.rumox.R;
import com.rudra.rumox.commands.CommandProcessor;
import com.rudra.rumox.service.RumoxListenService;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements CommandProcessor.Callback {
    private TextView statusText, logText;
    private Button speakBtn;
    private ToggleButton alwaysListenToggle;
    private ScrollView logScroll;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private CommandProcessor commandProcessor;
    private static final int PERM_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        statusText = findViewById(R.id.statusText);
        logText = findViewById(R.id.logText);
        speakBtn = findViewById(R.id.speakBtn);
        alwaysListenToggle = findViewById(R.id.alwaysListenToggle);
        logScroll = findViewById(R.id.logScroll);
        commandProcessor = new CommandProcessor(this, this);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US); tts.setSpeechRate(1.0f); tts.setPitch(1.1f);
                ttsReady = true;
                speak("RUMOX initialized. Tap SPEAK and give your command, boss!");
            }
        });

        speakBtn.setOnClickListener(v -> {
            if (checkPerms()) startListening(); else requestPerms();
        });

        alwaysListenToggle.setOnCheckedChangeListener((btn, on) -> {
            if (on) {
                Intent si = new Intent(this, RumoxListenService.class);
                try { startForegroundService(si); } catch(Exception e) { startService(si); }
                speak("Always listen mode ON! I'm always here boss! 👂");
                statusText.setText("👂 Always Listening - Foreground");
                speakBtn.setEnabled(false);
            } else {
                stopService(new Intent(this, RumoxListenService.class));
                speak("Always listen mode OFF, boss.");
                statusText.setText("💤 Tap SPEAK to command me");
                speakBtn.setEnabled(true);
            }
        });

        if (!checkPerms()) requestPerms();
    }

    private void startListening() {
        statusText.setText("🎤 Listening... Speak now!");
        speakBtn.setEnabled(false);
        if (speechRecognizer != null) speechRecognizer.destroy();
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onResults(Bundle r) {
                ArrayList<String> m = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (m != null && !m.isEmpty()) { addLog("You: "+m.get(0)); commandProcessor.process(m.get(0)); }
                speakBtn.setEnabled(true); speakBtn.setText("🎤  SPEAK");
            }
            @Override public void onError(int e) { statusText.setText("❌ Didn't catch that. Tap again!"); speakBtn.setEnabled(true); speakBtn.setText("🎤  SPEAK"); }
            @Override public void onReadyForSpeech(Bundle p) { statusText.setText("🎤 Speak now..."); }
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() { statusText.setText("⏳ Processing..."); }
            @Override public void onPartialResults(Bundle b) {
                ArrayList<String> p = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (p != null && !p.isEmpty()) statusText.setText("Hearing: "+p.get(0));
            }
            @Override public void onEvent(int i, Bundle b) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechRecognizer.startListening(intent);
    }

    @Override public void speak(String text) { runOnUiThread(() -> { addLog("RUMOX: "+text); if(ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null); }); }
    @Override public void updateStatus(String text) { runOnUiThread(() -> statusText.setText(text)); }
    @Override public void addLog(String text) {
        runOnUiThread(() -> {
            String cur = logText.getText().toString();
            String nl = text+"\n"+cur;
            if(nl.length()>2000) nl=nl.substring(0,2000);
            logText.setText(nl);
            logScroll.post(() -> logScroll.fullScroll(ScrollView.FOCUS_UP));
        });
    }

    private boolean checkPerms() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)==PackageManager.PERMISSION_GRANTED
            && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)==PackageManager.PERMISSION_GRANTED;
    }
    private void requestPerms() {
        ActivityCompat.requestPermissions(this, new String[]{
            Manifest.permission.RECORD_AUDIO, Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS, Manifest.permission.READ_PHONE_STATE
        }, PERM_CODE);
    }
    @Override public void onRequestPermissionsResult(int code, @NonNull String[] p, @NonNull int[] r) {
        super.onRequestPermissionsResult(code, p, r);
        boolean all = true; for(int x:r) if(x!=PackageManager.PERMISSION_GRANTED) all=false;
        if(all) Toast.makeText(this,"All permissions granted! ✅",Toast.LENGTH_SHORT).show();
        else Toast.makeText(this,"Some permissions denied. Some features may not work.",Toast.LENGTH_LONG).show();
    }
    @Override protected void onDestroy() { super.onDestroy(); if(tts!=null)tts.shutdown(); if(speechRecognizer!=null)speechRecognizer.destroy(); }
}
