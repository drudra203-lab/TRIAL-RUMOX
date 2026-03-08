package com.rudra.rumox.service;

import android.app.*;
import android.content.Intent;
import android.os.IBinder;
import android.speech.*;
import android.speech.tts.TextToSpeech;
import androidx.core.app.NotificationCompat;
import com.rudra.rumox.R;
import com.rudra.rumox.commands.CommandProcessor;
import com.rudra.rumox.ui.MainActivity;
import java.util.*;

public class RumoxListenService extends Service implements CommandProcessor.Callback {
    private static final String CHANNEL_ID = "rumox_channel";
    private SpeechRecognizer recognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private CommandProcessor processor;
    private boolean isListening = false;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        processor = new CommandProcessor(this, this);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) { tts.setLanguage(Locale.US); tts.setSpeechRate(1.0f); ttsReady = true; }
        });
        startForeground(1, buildNotification());
        startContinuousListening();
    }

    private void startContinuousListening() {
        if (isListening) return;
        isListening = true;
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onResults(Bundle r) {
                ArrayList<String> m = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (m != null && !m.isEmpty()) processor.process(m.get(0));
                isListening = false;
                new android.os.Handler().postDelayed(() -> startContinuousListening(), 1000);
            }
            @Override public void onError(int e) { isListening = false; new android.os.Handler().postDelayed(() -> startContinuousListening(), 2000); }
            @Override public void onReadyForSpeech(Bundle p) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float v) {}
            @Override public void onBufferReceived(byte[] b) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle b) {}
            @Override public void onEvent(int i, Bundle b) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        try { recognizer.startListening(intent); } catch (Exception e) { isListening = false; }
    }

    private Notification buildNotification() {
        Intent ni = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, ni, PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("RUMOX is Listening 👂")
            .setContentText("Tap to open RUMOX")
            .setSmallIcon(R.drawable.ic_rumox)
            .setContentIntent(pi)
            .setOngoing(true).build();
    }

    private void createChannel() {
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "RUMOX", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("RUMOX voice assistant");
        ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }

    @Override public void speak(String text) { if (ttsReady) tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null); }
    @Override public void updateStatus(String text) {}
    @Override public void addLog(String text) {}
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() { super.onDestroy(); if(tts!=null)tts.shutdown(); if(recognizer!=null)recognizer.destroy(); }
}
