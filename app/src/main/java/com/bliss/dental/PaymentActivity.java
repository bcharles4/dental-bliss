package com.bliss.dental;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioGroup;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bliss.dental.R;

public class PaymentActivity extends AppCompatActivity {

    private RadioGroup paymentOptions;
    private ImageView paymentQrImage;
    private Button btnConfirmReceipt, btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_payment);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        paymentOptions = findViewById(R.id.paymentOptions);
        paymentQrImage = findViewById(R.id.paymentQrImage);
        btnConfirmReceipt = findViewById(R.id.btnConfirmReceipt);
        btnBack = findViewById(R.id.btnBack);

        // Show corresponding QR based on selected payment
        paymentOptions.setOnCheckedChangeListener((group, checkedId) -> {
            paymentQrImage.setVisibility(View.VISIBLE);

            if (checkedId == R.id.radioGCash) {
                paymentQrImage.setImageResource(R.drawable.qr_gcash);
            } else if (checkedId == R.id.radioBank) {
                paymentQrImage.setImageResource(R.drawable.qr_bdo);
            } else if (checkedId == R.id.radioCash) {
                paymentQrImage.setImageResource(R.drawable.qr_cash);
            } else {
                paymentQrImage.setVisibility(View.GONE);
            }
        });

        // Confirm receipt button
        btnConfirmReceipt.setOnClickListener(v -> {
            // You can add logic here to confirm payment or go back to dashboard
            finish();
        });

        // Back button
        btnBack.setOnClickListener(v -> finish());
    }
}
