package com.example.healthassistant.fragment;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import com.bumptech.glide.signature.ObjectKey;
import com.example.healthassistant.R;
import com.example.healthassistant.activity.FavoritesActivity;
import com.example.healthassistant.activity.LoginActivity;
import com.example.healthassistant.activity.PersonalInfoActivity;
import com.example.healthassistant.data.model.UserDTO;
import com.example.healthassistant.data.network.AppDatabase; // 【1. 新增】导入 AppDatabase
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.Executors; // 【2. 新增】导入 Executors

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MeFragment extends Fragment {

    private static final String TAG = "MeFragment";
    public static final String PREFS_NAME = "user_info";
    public static final String KEY_AUTH_TOKEN = "auth_token";

    private ImageView ivAvatar;
    private TextView tvUsername;
    private SharedPreferences sharedPreferences;
    private UserApiService apiService;
    private AppDatabase db;
    private Uri tempImageUri = null;

    private ActivityResultLauncher<String[]> requestPermissionLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> selectImageLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initLaunchers();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_me, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        bindViews(view);
        if (getContext() != null) {
            sharedPreferences = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            apiService = RetrofitClient.getUserApiService(getContext());
            db = AppDatabase.getDatabase(getContext());
        }
        setupClickListeners();
    }

    @Override
    public void onResume() {
        super.onResume();
        // 检查token是否存在，如果不存在则直接跳转登录页
        if (sharedPreferences.getString(KEY_AUTH_TOKEN, null) == null) {
            goToLogin();
        } else {
            fetchAndDisplayUserInfo();
        }
    }

    private void showLogoutDialog() {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("退出登录")
                .setMessage("您确定要退出当前账号吗？所有本地缓存数据将被清除。")
                .setPositiveButton("确定退出", (dialog, which) -> {
                    // 用户确认后，执行完整的登出操作
                    performLogout();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void performLogout() {
        if (getContext() == null) return;
        Toast.makeText(getContext(), "正在退出登录...", Toast.LENGTH_SHORT).show();

        // 登出操作必须在后台线程执行
        Executors.newSingleThreadExecutor().execute(() -> {
            // 1. 清缓存：清空所有用户数据表
            db.calorieDao().clearAll();
            db.exerciseDao().clearAll();
            db.sleepDao().clearAll();
            // ... 如果有其他表，也在这里清空 ...

            // 2. 清Token
            sharedPreferences.edit().remove(KEY_AUTH_TOKEN).apply();

            // 3. 清任务栈并跳转（回到UI线程）
            if (getActivity() != null) {
                getActivity().runOnUiThread(this::goToLogin);
            }
        });
    }

    private void goToLogin() {
        if (getContext() == null) return;
        Intent intent = new Intent(getContext(), LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) {
            getActivity().finish();
        }
    }


    // --- 其他方法保持不变，但为了完整性全部提供 ---

    private void initLaunchers() {
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), permissions -> {
            boolean cameraGranted = Boolean.TRUE.equals(permissions.get(Manifest.permission.CAMERA));
            String storagePermission = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;
            boolean storageGranted = Boolean.TRUE.equals(permissions.get(storagePermission));
            if (cameraGranted) { launchCamera(); } else if (storageGranted) { launchGallery(); } else { Toast.makeText(getContext(), "获取权限失败", Toast.LENGTH_SHORT).show(); }
        });
        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (success && tempImageUri != null) { uploadImage(tempImageUri); }
        });
        selectImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) { uploadImage(uri); }
        });
    }

    private void bindViews(View view) {
        ivAvatar = view.findViewById(R.id.iv_avatar);
        tvUsername = view.findViewById(R.id.tv_username);
        Button btnLogout = view.findViewById(R.id.btn_logout);
        //按钮直接调用新的登出对话框方法
        btnLogout.setOnClickListener(v -> showLogoutDialog());
        CardView personalInfoCard = view.findViewById(R.id.card_personal_info);
        personalInfoCard.setOnClickListener(v -> {
            if(getContext() != null) {
                startActivity(new Intent(getContext(), PersonalInfoActivity.class));
            }
        });

        CardView favoritesCard = view.findViewById(R.id.card_favorites);
        favoritesCard.setOnClickListener(v -> {
            if (getContext() != null) {
                startActivity(new Intent(getContext(), FavoritesActivity.class));
            }
        });
    }

    private void setupClickListeners() {
        ivAvatar.setOnClickListener(v -> showImageSourceDialog());
    }

    private void showImageSourceDialog() {
        if(getContext() == null) return;
        new AlertDialog.Builder(getContext()).setTitle("更换头像").setItems(new String[]{"拍照", "从相册选择"}, (dialog, which) -> {
            if (which == 0) { checkAndRequestCameraPermission(); } else { checkAndRequestStoragePermission(); }
        }).show();
    }

    private void checkAndRequestCameraPermission() {
        if (getContext() != null && ContextCompat.checkSelfPermission(getContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestPermissionLauncher.launch(new String[]{Manifest.permission.CAMERA});
        }
    }

    private void checkAndRequestStoragePermission() {
        String permission = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (getContext() != null && ContextCompat.checkSelfPermission(getContext(), permission) == PackageManager.PERMISSION_GRANTED) {
            launchGallery();
        } else {
            requestPermissionLauncher.launch(new String[]{permission});
        }
    }

    private void launchCamera() {
        if (getContext() == null) return;
        File tempFile = new File(getContext().getCacheDir(), "temp_image.jpg");
        tempImageUri = FileProvider.getUriForFile(getContext(), "com.example.healthassistant.fileprovider", tempFile);
        takePictureLauncher.launch(tempImageUri);
    }

    private void launchGallery() {
        selectImageLauncher.launch("image/*");
    }

    private void uploadImage(Uri imageUri) {
        if (getContext() == null || apiService == null) return;
        Toast.makeText(getContext(), "正在上传头像...", Toast.LENGTH_SHORT).show();
        Glide.with(this).load(imageUri).apply(RequestOptions.circleCropTransform()).into(ivAvatar);
        File file = createTempFileFromUri(getContext(), imageUri, "avatar_upload.jpg");
        if (file == null) { Toast.makeText(getContext(), "创建上传文件失败", Toast.LENGTH_SHORT).show(); return; }
        RequestBody requestFile = RequestBody.create(MediaType.parse(getContext().getContentResolver().getType(imageUri)), file);
        MultipartBody.Part body = MultipartBody.Part.createFormData("avatar", file.getName(), requestFile);
        apiService.uploadAvatar(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NonNull Call<ResponseBody> call, @NonNull Response<ResponseBody> response) {
                if (isAdded() && response.isSuccessful()) {
                    Toast.makeText(getContext(), "头像上传成功！", Toast.LENGTH_SHORT).show();
                    fetchAndDisplayUserInfo();
                } else if(isAdded()) {
                    Log.e(TAG, "上传失败: " + response.code());
                    Toast.makeText(getContext(), "上传失败，请重试", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<ResponseBody> call, @NonNull Throwable t) {
                if(isAdded()) {
                    Log.e(TAG, "上传网络错误", t);
                    Toast.makeText(getContext(), "上传失败: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private File createTempFileFromUri(Context context, Uri uri, String fileName) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) return null;
            File file = new File(context.getCacheDir(), fileName);
            try (OutputStream outputStream = new FileOutputStream(file)) {
                byte[] buffer = new byte[4 * 1024];
                int read;
                while ((read = inputStream.read(buffer)) != -1) { outputStream.write(buffer, 0, read); }
                outputStream.flush();
            }
            return file;
        } catch (Exception e) {
            Log.e(TAG, "创建临时文件失败", e); return null;
        }
    }

    private void fetchAndDisplayUserInfo() {
        if (apiService == null) return;

        apiService.getUserProfile().enqueue(new Callback<UserDTO>() {
            @Override
            public void onResponse(@NonNull Call<UserDTO> call, @NonNull Response<UserDTO> response) {
                if (!isAdded()) return;
                if (response.isSuccessful() && response.body() != null) {
                    UserDTO user = response.body();
                    tvUsername.setText(user.getUsername());
                    if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty() && getContext() != null) {
                        String fullAvatarUrl = RetrofitClient.BASE_URL.endsWith("/") ?
                                RetrofitClient.BASE_URL.substring(0, RetrofitClient.BASE_URL.length() - 1) + user.getAvatarUrl() :
                                RetrofitClient.BASE_URL + user.getAvatarUrl();

                        Log.d(TAG, "正在加载头像URL: " + fullAvatarUrl);

                        Glide.with(MeFragment.this)
                                .load(fullAvatarUrl)
                                .apply(RequestOptions.circleCropTransform())
                                .placeholder(R.drawable.ic_avatar_placeholder)
                                .error(R.drawable.ic_avatar_placeholder)
                                .signature(new ObjectKey(System.currentTimeMillis()))
                                .into(ivAvatar);
                    } else {
                        ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
                    }
                } else {
                    // Token失效或后端错误
                    tvUsername.setText("请重新登录");
                    ivAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
                    // 执行登出，清除无效Token并跳转
                    performLogout();
                }
            }
            @Override
            public void onFailure(@NonNull Call<UserDTO> call, @NonNull Throwable t) {
                if (!isAdded()) return;
                tvUsername.setText("加载失败");
                Log.e(TAG, "网络错误", t);
                Toast.makeText(getContext(), "网络连接失败", Toast.LENGTH_SHORT).show();
            }
        });
    }
}