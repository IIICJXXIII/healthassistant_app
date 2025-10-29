package com.example.healthassistant.data.network;

import com.example.healthassistant.data.model.BodyMetricRecord;
import com.example.healthassistant.data.model.CalorieRecord;
import com.example.healthassistant.data.model.Content;
import com.example.healthassistant.data.model.ExerciseRecord;
import com.example.healthassistant.data.model.LoginRequest;
import com.example.healthassistant.data.model.LoginResponse;
import com.example.healthassistant.data.model.RegisterRequest;
import com.example.healthassistant.data.model.RegisterResponse;
import com.example.healthassistant.data.model.SleepRecord;
import com.example.healthassistant.data.model.UserDTO;

import java.util.List;
import okhttp3.MultipartBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;

public interface UserApiService {
    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest loginRequest);
    @POST("api/auth/register")
    Call<RegisterResponse> register(@Body RegisterRequest registerRequest);
    @GET("/api/user/profile")
    Call<UserDTO> getUserProfile();
    @Multipart
    @POST("api/user/avatar")
    Call<ResponseBody> uploadAvatar(@Part MultipartBody.Part avatar);
    @GET("api/calories")
    Call<List<CalorieRecord>> getAllCalorieRecords();
    @POST("api/calories")
    Call<CalorieRecord> saveCalorieRecord(@Body CalorieRecord record);
    @PUT("api/calories/{id}")
    Call<CalorieRecord> updateCalorieRecord(@Path("id") Long id, @Body CalorieRecord record);
    @DELETE("api/calories/{id}")
    Call<Void> deleteCalorieRecord(@Path("id") Long id);
    @GET("api/exercises")
    Call<List<ExerciseRecord>> getAllExerciseRecords();
    @POST("api/exercises")
    Call<ExerciseRecord> saveExerciseRecord(@Body ExerciseRecord record);
    @PUT("api/exercises/{id}")
    Call<ExerciseRecord> updateExerciseRecord(@Path("id") Long id, @Body ExerciseRecord record);
    @DELETE("api/exercises/{id}")
    Call<Void> deleteExerciseRecord(@Path("id") Long id);
    @GET("api/sleep")
    Call<List<SleepRecord>> getAllSleepRecords();
    @POST("api/sleep")
    Call<SleepRecord> saveSleepRecord(@Body SleepRecord record);
    @PUT("api/sleep/{id}")
    Call<SleepRecord> updateSleepRecord(@Path("id") Long id, @Body SleepRecord record);
    @DELETE("api/sleep/{id}")
    Call<Void> deleteSleepRecord(@Path("id") Long id);
    @GET("api/content")
    Call<List<Content>> getAllContent(); // 后端返回的是ContentDto，但字段与Content兼容
    @POST("api/content/{contentId}/favorite")
    Call<Void> addFavorite(@Path("contentId") Long contentId);
    @DELETE("api/content/{contentId}/favorite")
    Call<Void> removeFavorite(@Path("contentId") Long contentId);
    @GET("api/content/favorites")
    Call<List<Content>> getFavoritedContent();
    @POST("api/content/discover")
    Call<Content> discoverNewContent();
    @GET("api/bodymetrics/latest")
    Call<BodyMetricRecord> getLatestBodyMetric();
    @POST("api/bodymetrics")
    Call<BodyMetricRecord> saveBodyMetric(@Body BodyMetricRecord record);
    @GET("api/bodymetrics/history")
    Call<List<BodyMetricRecord>> getBodyMetricHistory();
    @DELETE("api/bodymetrics/{id}")
    Call<Void> deleteBodyMetricRecord(@Path("id") Long id);
    @PUT("api/user/profile")
    Call<UserDTO> updateUserProfile(@Body UserDTO userDTO);
    @PUT("api/bodymetrics/{id}")
    Call<BodyMetricRecord> updateBodyMetricRecord(@Path("id") Long id, @Body BodyMetricRecord record);
}