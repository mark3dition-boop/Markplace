package com.example.markplace;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class MainActivity extends AppCompatActivity {

    private Button btnTabMarketplace, btnTabMyListings;
    private TextView tvNotifBadge;
    private SessionManager sessionManager;
    private int unreadCount = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        btnTabMarketplace = findViewById(R.id.btnTabMarketplace);
        btnTabMyListings = findViewById(R.id.btnTabMyListings);
        tvNotifBadge = findViewById(R.id.tvNotifBadge);
        FrameLayout btnNotif = findViewById(R.id.btnNotif);
        ImageView btnProfile = findViewById(R.id.btnProfile);
        FloatingActionButton fabAddListing = findViewById(R.id.fabAddListing);

        updateNotifBadge();

        // Tampilkan tab Marketplace secara default
        if (savedInstanceState == null) {
            showTab(false);
        }

        btnTabMarketplace.setOnClickListener(v -> showTab(false));
        btnTabMyListings.setOnClickListener(v -> showTab(true));

        btnNotif.setOnClickListener(v -> showNotificationsDialog());
        btnProfile.setOnClickListener(this::showProfileMenu);

        fabAddListing.setOnClickListener(v -> {
            // TODO: Pindah ke CreateListingActivity
            Toast.makeText(this, "Membuka Create New Listing", Toast.LENGTH_SHORT).show();
        });
    }

    private void showTab(boolean isMyListings) {
        Fragment fragment = ProductListFragment.newInstance(isMyListings);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();

        int orange = ContextCompat.getColor(this, R.color.primary_orange);
        int gray = ContextCompat.getColor(this, R.color.border_gray);
        int white = ContextCompat.getColor(this, R.color.surface_white);
        int dark = ContextCompat.getColor(this, R.color.text_dark);

        if (isMyListings) {
            btnTabMyListings.setBackgroundTintList(ColorStateList.valueOf(orange));
            btnTabMyListings.setTextColor(white);
            btnTabMarketplace.setBackgroundTintList(ColorStateList.valueOf(gray));
            btnTabMarketplace.setTextColor(dark);
        } else {
            btnTabMarketplace.setBackgroundTintList(ColorStateList.valueOf(orange));
            btnTabMarketplace.setTextColor(white);
            btnTabMyListings.setBackgroundTintList(ColorStateList.valueOf(gray));
            btnTabMyListings.setTextColor(dark);
        }
    }

    private void showNotificationsDialog() {
        String[] notifs = {
                "siti_aminah (5 mins ago): Halo kak, harga MacBook masih bisa nego?",
                "budi_binus (1 hour ago): Apakah keyboard masih ready?"
        };

        new AlertDialog.Builder(this)
                .setTitle("Notifications")
                .setItems(notifs, (dialog, which) -> {
                    if (unreadCount > 0) {
                        unreadCount--;
                        updateNotifBadge();
                    }
                    // TODO: Pindah ke ProductDetailActivity
                    Toast.makeText(this, "Membuka produk dari notifikasi", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void updateNotifBadge() {
        if (unreadCount > 0) {
            tvNotifBadge.setText(String.valueOf(unreadCount));
            tvNotifBadge.setVisibility(View.VISIBLE);
        } else {
            tvNotifBadge.setVisibility(View.GONE);
        }
    }

    private void showProfileMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "Edit Profile");
        popup.getMenu().add(0, 2, 1, "Logout");
        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                // TODO: Pindah ke EditProfileActivity
                Toast.makeText(this, "Membuka Edit Profile", Toast.LENGTH_SHORT).show();
                return true;
            } else if (item.getItemId() == 2) {
                sessionManager.clearSession();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return true;
            }
            return false;
        });
        popup.show();
    }
}