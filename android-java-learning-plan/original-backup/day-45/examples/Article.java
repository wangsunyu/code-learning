package com.example.day45;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.Keep;

/**
 * 新闻数据模型示例：同时被 Gson 反序列化和 Android Parcelable 传递使用。
 *
 * 关键点：
 * 1. 无参构造器供 Gson 通过反射实例化，必须被 R8 保留。
 * 2. 字段名供 Gson 按名称映射 JSON key，不能混淆。
 * 3. CREATOR 字段和 Parcel 构造器供 Android 框架反射访问，必须保留。
 */
@Keep
public class Article implements Parcelable {

  private String title;
  private String url;
  private long publishedAt;

  // Gson 需要的无参构造器
  public Article() {
  }

  public Article(String title, String url, long publishedAt) {
    this.title = title;
    this.url = url;
    this.publishedAt = publishedAt;
  }

  protected Article(Parcel in) {
    title = in.readString();
    url = in.readString();
    publishedAt = in.readLong();
  }

  @Override
  public void writeToParcel(Parcel dest, int flags) {
    dest.writeString(title);
    dest.writeString(url);
    dest.writeLong(publishedAt);
  }

  @Override
  public int describeContents() {
    return 0;
  }

  public static final Creator<Article> CREATOR = new Creator<Article>() {
    @Override
    public Article createFromParcel(Parcel in) {
      return new Article(in);
    }

    @Override
    public Article[] newArray(int size) {
      return new Article[size];
    }
  };

  public String getTitle() {
    return title;
  }

  public String getUrl() {
    return url;
  }

  public long getPublishedAt() {
    return publishedAt;
  }
}
