package com.example.markplace;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.button.MaterialButton;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ProductDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PRODUCT_ID = "extra_product_id";
    public static final String EXTRA_PRODUCT_NAME = "extra_product_name";
    public static final String EXTRA_PRODUCT_PRICE = "extra_product_price";
    public static final String EXTRA_PRODUCT_DESC = "extra_product_desc";
    public static final String EXTRA_SELLER_USERNAME = "extra_seller_username";
    public static final String EXTRA_SELLER_FULLNAME = "extra_seller_fullname";
    public static final String EXTRA_SELLER_LAST_ACTIVE = "extra_seller_last_active";
    public static final String EXTRA_IS_SOLD = "extra_is_sold";

    private static final int MAX_COMMENT_LENGTH = 500;

    private TextView tvSoldBadge, tvImageCounter, tvCommentHeader, tvEmptyComments, tvCharCounter;
    private MaterialButton btnMarkAsSold;
    private EditText etCommentInput;

    private boolean isSold;
    private int productId;
    private String currentUsername;
    private String currentFullName;

    private List<Comment> commentList;
    private CommentAdapter commentAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        // Ambil data sesi dari bmart_prefs (sesuai SessionManager di AX00)
        SharedPreferences prefs = getSharedPreferences("bmart_prefs", MODE_PRIVATE);
        currentUsername = prefs.getString("bmart_username", "mark_binus");
        currentFullName = prefs.getString("bmart_fullname", "Mark Binus");

        // Ambil data produk dari Intent (dengan fallback dummy untuk testing langsung)
        productId = getIntent().getIntExtra(EXTRA_PRODUCT_ID, 1);
        String name = getIntent().getStringExtra(EXTRA_PRODUCT_NAME);
        if (name == null) name = "Kalkulator Ilmiah Casio fx-991EX";
        double price = getIntent().getDoubleExtra(EXTRA_PRODUCT_PRICE, 150000);
        String desc = getIntent().getStringExtra(EXTRA_PRODUCT_DESC);
        if (desc == null) desc = "Kondisi mulus 95%, lengkap dengan tutup dan manual. Siap COD area BINUS Anggrek/Syahdan.";
        String sellerUsername = getIntent().getStringExtra(EXTRA_SELLER_USERNAME);
        if (sellerUsername == null) sellerUsername = "budi_binus";
        String sellerFullName = getIntent().getStringExtra(EXTRA_SELLER_FULLNAME);
        if (sellerFullName == null) sellerFullName = "Budi Santoso";
        String sellerLastActive = getIntent().getStringExtra(EXTRA_SELLER_LAST_ACTIVE);
        if (sellerLastActive == null) sellerLastActive = "Aktif 10 menit lalu";
        isSold = getIntent().getBooleanExtra(EXTRA_IS_SOLD, false);

        // Bind Views
        ImageButton btnBack = findViewById(R.id.btnBack);
        tvSoldBadge = findViewById(R.id.tvSoldBadge);
        ViewPager2 vpImages = findViewById(R.id.vpProductImages);
        tvImageCounter = findViewById(R.id.tvImageCounter);
        TextView tvPrice = findViewById(R.id.tvProductPrice);
        TextView tvName = findViewById(R.id.tvProductName);
        TextView tvDesc = findViewById(R.id.tvProductDescription);
        TextView tvSellerName = findViewById(R.id.tvSellerName);
        TextView tvSellerLastActive = findViewById(R.id.tvSellerLastActive);
        LinearLayout layoutBuyerSection = findViewById(R.id.layoutBuyerSection);
        LinearLayout layoutSellerActions = findViewById(R.id.layoutSellerActions);
        MaterialButton btnEdit = findViewById(R.id.btnEditProduct);
        btnMarkAsSold = findViewById(R.id.btnMarkAsSold);
        MaterialButton btnDelete = findViewById(R.id.btnDeleteProduct);
        tvCommentHeader = findViewById(R.id.tvCommentHeader);
        tvEmptyComments = findViewById(R.id.tvEmptyComments);
        RecyclerView rvComments = findViewById(R.id.rvComments);
        etCommentInput = findViewById(R.id.etCommentInput);
        MaterialButton btnSendComment = findViewById(R.id.btnSendComment);
        tvCharCounter = findViewById(R.id.tvCharCounter);

        // Set data produk
        tvName.setText(name);
        tvPrice.setText(formatRupiah(price));
        tvDesc.setText(desc);
        tvSellerName.setText(sellerFullName + " (@" + sellerUsername + ")");
        tvSellerLastActive.setText(sellerLastActive);
        updateSoldUI();

        btnBack.setOnClickListener(v -> finish());

        // Setup Galeri Gambar Dummy (ganti dengan drawable Anda sendiri bila sudah ada)
        List<Integer> dummyImages = Arrays.asList(
                android.R.drawable.ic_menu_gallery,
                android.R.drawable.ic_menu_camera,
                android.R.drawable.ic_menu_report_image
        );
        ImageGalleryAdapter galleryAdapter = new ImageGalleryAdapter(dummyImages);
        vpImages.setAdapter(galleryAdapter);
        tvImageCounter.setText("1 / " + dummyImages.size());
        vpImages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                tvImageCounter.setText((position + 1) + " / " + dummyImages.size());
            }
        });

        // Mode Pembeli vs Mode Penjual
        boolean isOwner = currentUsername != null && currentUsername.equalsIgnoreCase(sellerUsername);
        if (isOwner) {
            layoutBuyerSection.setVisibility(View.GONE);
            layoutSellerActions.setVisibility(View.VISIBLE);
        } else {
            layoutBuyerSection.setVisibility(View.VISIBLE);
            layoutSellerActions.setVisibility(View.GONE);
        }

        // Aksi Penjual
        btnEdit.setOnClickListener(v ->
                Toast.makeText(this, "Navigasi ke EditProductActivity (ID: " + productId + ")", Toast.LENGTH_SHORT).show());

        btnMarkAsSold.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Tandai Terjual")
                .setMessage("Yakin ingin menandai barang ini sebagai SOLD?")
                .setPositiveButton("Ya, Terjual", (dialog, which) -> {
                    isSold = true;
                    updateSoldUI();
                    Toast.makeText(this, "Status produk diubah menjadi SOLD", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Batal", null)
                .show());

        btnDelete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Hapus Listing")
                .setMessage("Barang yang dihapus tidak dapat dikembalikan. Lanjutkan?")
                .setPositiveButton("Hapus", (dialog, which) -> {
                    Toast.makeText(this, "Listing berhasil dihapus (dummy)", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show());

        // Setup Komentar Dummy
        commentList = new ArrayList<>();
        commentList.add(new Comment(1, productId, "siti_binus", "Siti Rahma",
                "Masih tersedia kak? Bisa kurang dikit?", "2 jam lalu"));
        commentList.add(new Comment(2, productId, sellerUsername, sellerFullName,
                "Masih kak, nett di harga tertera ya.", "1 jam lalu"));

        commentAdapter = new CommentAdapter(commentList);
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        rvComments.setAdapter(commentAdapter);
        updateCommentHeader();

        // Counter Karakter (maks. 500)
        etCommentInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int len = s.length();
                tvCharCounter.setText(len + "/" + MAX_COMMENT_LENGTH);
                tvCharCounter.setTextColor(len >= MAX_COMMENT_LENGTH ? 0xFFDC2626 : 0xFF9CA3AF);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSendComment.setOnClickListener(v -> {
            String text = etCommentInput.getText().toString().trim();
            if (text.isEmpty()) {
                etCommentInput.setError("Komentar tidak boleh kosong");
                return;
            }
            if (text.length() > MAX_COMMENT_LENGTH) {
                etCommentInput.setError("Maksimal 500 karakter");
                return;
            }
            commentList.add(new Comment(commentList.size() + 1, productId,
                    currentUsername, currentFullName, text, "Baru saja"));
            commentAdapter.notifyItemInserted(commentList.size() - 1);
            etCommentInput.setText("");
            updateCommentHeader();
            Toast.makeText(this, "Komentar terkirim", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateSoldUI() {
        tvSoldBadge.setVisibility(isSold ? View.VISIBLE : View.GONE);
        if (btnMarkAsSold != null) {
            btnMarkAsSold.setEnabled(!isSold);
            btnMarkAsSold.setText(isSold ? "Sold" : "Mark Sold");
        }
    }

    private void updateCommentHeader() {
        tvCommentHeader.setText("Komentar (" + commentList.size() + ")");
        tvEmptyComments.setVisibility(commentList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String formatRupiah(double amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("in", "ID"));
        format.setMaximumFractionDigits(0);
        return format.format(amount);
    }
}