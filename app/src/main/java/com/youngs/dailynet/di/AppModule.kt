package com.youngs.dailynet.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.youngs.dailynet.data.local.entity.dao.DailyRecordDao
import com.youngs.dailynet.data.local.AppDatabase
import com.youngs.dailynet.data.local.MIGRATION_6_7
import com.youngs.dailynet.data.local.MIGRATION_7_8
import com.youngs.dailynet.data.local.MIGRATION_8_9
import com.youngs.dailynet.data.local.MIGRATION_9_10
import com.youngs.dailynet.data.local.MIGRATION_10_11
import com.youngs.dailynet.data.local.MIGRATION_11_12
import com.youngs.dailynet.data.local.MIGRATION_12_13
import com.youngs.dailynet.data.local.MIGRATION_13_14
import com.youngs.dailynet.data.local.MIGRATION_14_15
import com.youngs.dailynet.data.local.MIGRATION_15_16
import com.youngs.dailynet.data.local.MIGRATION_16_17
import com.youngs.dailynet.data.local.MIGRATION_17_18
import com.youngs.dailynet.data.local.MIGRATION_18_19
import com.youngs.dailynet.data.local.MIGRATION_19_20
import com.youngs.dailynet.data.local.MIGRATION_20_21
import com.youngs.dailynet.data.local.MIGRATION_21_22
import com.youngs.dailynet.data.local.entity.dao.ExercisePassDao
import com.youngs.dailynet.data.local.entity.dao.GoalDao
import com.youngs.dailynet.data.local.entity.dao.FavoriteDao
import com.youngs.dailynet.data.local.entity.dao.InbodyDao
import com.youngs.dailynet.data.network.DailyNetApiService
import com.youngs.dailynet.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.youngs.dailynet.data.local.entity.dao.UserProfileDao
import com.youngs.dailynet.data.network.BillingManager
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(Constants.CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS) // 숫자와 단위를 쌍으로 입력
            .readTimeout(Constants.REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .writeTimeout(Constants.REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)       // 연결 실패 시 재시도 여부
            .build()
    }
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideDailyNetApiService(retrofit: Retrofit): DailyNetApiService {
        return retrofit.create(DailyNetApiService::class.java)
    }

    /**
     * 구글 캘린더 API. 분석 서버와 주소가 달라 Retrofit을 따로 만든다.
     * 캘린더는 금방 답하므로 분석 서버용 120초 대신 30초로 끊는다.
     */
    @Provides
    @Singleton
    fun provideGoogleCalendarApi(okHttpClient: OkHttpClient): com.youngs.dailynet.data.network.GoogleCalendarApi {
        val client = okHttpClient.newBuilder()
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/calendar/v3/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(com.youngs.dailynet.data.network.GoogleCalendarApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAppCheck(@ApplicationContext context: Context): FirebaseAppCheck {
        // Firebase가 이미 초기화되어 있어야 합니다.
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val firebaseAppCheck = FirebaseAppCheck.getInstance()

        // Play Integrity 증명 공급자 등록
        firebaseAppCheck.installAppCheckProviderFactory(
            PlayIntegrityAppCheckProviderFactory.getInstance()
        )
        return firebaseAppCheck
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    /** 강제/권장 업데이트 기준 버전을 콘솔에서 받아오기 위한 원격 설정 */
    @Provides
    @Singleton
    fun provideRemoteConfig(): FirebaseRemoteConfig = FirebaseRemoteConfig.getInstance()

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "dailynet_db"
        )
            // 정의된 마이그레이션이 있으면 데이터를 지우지 않는다.
            // 컬럼을 추가할 때마다 여기에 새 마이그레이션을 등록해야 한다.
            .addMigrations(MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22)
            .fallbackToDestructiveMigration() // 마이그레이션이 없는 버전 조합일 때만 초기화
            .build()
    }

    @Provides
    fun provideDailyRecordDao(db: AppDatabase): DailyRecordDao = db.dailyRecordDao()

    @Provides
    fun provideUserProfileDao(db: AppDatabase): UserProfileDao = db.userProfileDao()

    @Provides
    fun provideFavoriteDao(db: AppDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun provideInbodyDao(db: AppDatabase): InbodyDao = db.inbodyDao()

    @Provides
    fun provideExercisePassDao(db: AppDatabase): ExercisePassDao = db.exercisePassDao()

    @Provides
    fun provideGoalDao(db: AppDatabase): GoalDao = db.goalDao()

    @Provides
    @Singleton
    fun provideBillingManager(
        @ApplicationContext context: Context
    ): BillingManager {
        return BillingManager(context)
    }
}