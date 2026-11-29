package com.example.moneywidget;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String API_URL =
            "https://api.frankfurter.dev/v1/latest?base=JPY&symbols=EUR";
    private static final double FALLBACK_RATE = 0.0057;
    private static final long RATE_TTL_MS = 60L * 60L * 1000L;
    private static final int[] AMOUNTS = {1000, 1500, 2000, 5000, 10000, 50000, 100000};

    private TextView rateText;
    private TextView conversionsText;
    private TextView customText;
    private EditText amountInput;
    private EditText rateInput;
    private double rate = FALLBACK_RATE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        rateText = (TextView) findViewById(R.id.text_rate);
        conversionsText = (TextView) findViewById(R.id.text_conversions);
        customText = (TextView) findViewById(R.id.text_custom);
        amountInput = (EditText) findViewById(R.id.input_amount);
        rateInput = (EditText) findViewById(R.id.input_rate);
        Button applyRateButton = (Button) findViewById(R.id.button_apply_rate);

        rate = loadCachedRate();
        render();

        amountInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateCustom();
            }
        });

        applyRateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = rateInput.getText().toString().trim();
                try {
                    double manual = Double.parseDouble(s);
                    if (manual > 0) {
                        onRateLoaded(manual);
                    }
                } catch (NumberFormatException e) {
                    rateInput.setError("Enter a valid rate");
                }
            }
        });

        maybeRefreshRate();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("rates", MODE_PRIVATE);
    }

    private boolean isRateFresh() {
        return System.currentTimeMillis() - prefs().getLong("fetched_at", 0) < RATE_TTL_MS;
    }

    private double loadCachedRate() {
        long bits = prefs().getLong("jpy_eur_bits", Double.doubleToRawLongBits(FALLBACK_RATE));
        return Double.longBitsToDouble(bits);
    }

    private void maybeRefreshRate() {
        if (!isRateFresh()) {
            new Thread(new RateLoader()).start();
        }
    }

    private void onRateLoaded(double newRate) {
        rate = newRate;
        prefs().edit()
                .putLong("jpy_eur_bits", Double.doubleToRawLongBits(newRate))
                .putLong("fetched_at", System.currentTimeMillis())
                .apply();
        render();
    }

    private void render() {
        String suffix = isRateFresh() ? "" : " (cached)";
        rateText.setText("1 JPY = " + String.format(Locale.US, "%.6f", rate) + " EUR" + suffix);
        StringBuilder sb = new StringBuilder();
        for (int amount : AMOUNTS) {
            sb.append(String.format(Locale.US, "%,d JPY = €%.2f%n", amount, amount * rate));
        }
        conversionsText.setText(sb.toString());
        updateCustom();
    }

    private void updateCustom() {
        String s = amountInput.getText().toString().trim();
        if (s.isEmpty()) {
            customText.setText("");
            return;
        }
        try {
            double amount = Double.parseDouble(s);
            customText.setText(s + " JPY = €" + String.format(Locale.US, "%.2f", amount * rate));
        } catch (NumberFormatException e) {
            customText.setText("");
        }
    }

    private double fetchRate() {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(API_URL).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder json = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                json.append(line);
            }
            reader.close();
            JSONObject obj = new JSONObject(json.toString());
            return obj.getJSONObject("rates").getDouble("EUR");
        } catch (Exception e) {
            return rate;
        }
    }

    private class RateLoader implements Runnable {
        @Override
        public void run() {
            final double newRate = fetchRate();
            runOnUiThread(new UiUpdater(newRate));
        }
    }

    private class UiUpdater implements Runnable {
        private final double newRate;

        UiUpdater(double newRate) {
            this.newRate = newRate;
        }

        @Override
        public void run() {
            onRateLoaded(newRate);
        }
    }
}
