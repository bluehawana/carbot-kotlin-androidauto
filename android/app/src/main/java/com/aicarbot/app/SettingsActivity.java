package com.aicarbot.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Button;
import android.widget.Toast;
import android.view.View;

public class SettingsActivity extends Activity {
    private CloudAIService cloudAIService;
    private com.aicarbot.app.config.PicovoiceConfig picovoiceConfig;
    private EditText apiKeyInput;
    private EditText modelInput;
    private EditText pvKeyInput;
    private EditText serverUrlInput;
    private android.widget.SeekBar seekSensitivity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        cloudAIService = new CloudAIService(this);
        picovoiceConfig = new com.aicarbot.app.config.PicovoiceConfig(this);
        apiKeyInput = findViewById(R.id.inputApiKey);
        modelInput = findViewById(R.id.inputModel);
        pvKeyInput = findViewById(R.id.inputPvKey);
        serverUrlInput = findViewById(R.id.inputServerUrl);
        seekSensitivity = findViewById(R.id.seekSensitivity);
        Button saveBtn = findViewById(R.id.btnSave);

        apiKeyInput.setText(cloudAIService.getApiKey());
        modelInput.setText(cloudAIService.getModel());
        pvKeyInput.setText(picovoiceConfig.isValidKeyConfigured() ? picovoiceConfig.getAccessKey() : "");
        // Load optional server URL
        android.content.SharedPreferences prefs = getSharedPreferences("cloud_ai_prefs", MODE_PRIVATE);
        String currentServerUrl = prefs.getString("server_url", "");
        serverUrlInput.setText(currentServerUrl);

        // Map sensitivity 0.1-0.95 to 10-95 range
        int progress = Math.round(picovoiceConfig.getSensitivity() * 100);
        if (progress < 10) progress = 10; if (progress > 95) progress = 95;
        seekSensitivity.setProgress(progress);

        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String key = apiKeyInput.getText().toString().trim();
                String model = modelInput.getText().toString().trim();
                String pvKey = pvKeyInput.getText().toString().trim();
                String serverUrl = serverUrlInput.getText().toString().trim();
                cloudAIService.setApiKey(key);
                if (!model.isEmpty()) cloudAIService.setModel(model);
                if (!pvKey.isEmpty()) picovoiceConfig.setAccessKey(pvKey);
                float sens = Math.max(10, Math.min(95, seekSensitivity.getProgress())) / 100f;
                picovoiceConfig.setSensitivity(sens);
                if (!serverUrl.isEmpty()) {
                    prefs.edit().putString("server_url", serverUrl).apply();
                } else {
                    prefs.edit().remove("server_url").apply();
                }
                Toast.makeText(SettingsActivity.this, "Settings saved", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
}
