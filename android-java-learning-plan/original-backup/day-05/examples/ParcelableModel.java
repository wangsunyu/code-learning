package com.example.day05;

import android.os.Parcel;
import android.os.Parcelable;
import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.List;

/**
 * 演示 Parcelable 的完整实现，包含嵌套 Parcelable 与 List。
 * 注意 writeToParcel 与 CREATOR 的字段顺序必须严格一致。
 */
public class ParcelableModel implements Parcelable {

    private final String userId;
    private final String nickname;
    private final int level;
    private final List<String> tags;
    private final Address address;

    public ParcelableModel(String userId, String nickname, int level,
                           List<String> tags, Address address) {
        this.userId = userId;
        this.nickname = nickname;
        this.level = level;
        this.tags = new ArrayList<>(tags);
        this.address = address;
    }

    protected ParcelableModel(@NonNull Parcel in) {
        this.userId = in.readString();
        this.nickname = in.readString();
        this.level = in.readInt();
        this.tags = in.createStringArrayList();
        this.address = in.readParcelable(Address.class.getClassLoader());
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(userId);
        dest.writeString(nickname);
        dest.writeInt(level);
        dest.writeStringList(tags);
        dest.writeParcelable(address, flags);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<ParcelableModel> CREATOR = new Creator<ParcelableModel>() {
        @Override
        public ParcelableModel createFromParcel(Parcel in) {
            return new ParcelableModel(in);
        }

        @Override
        public ParcelableModel[] newArray(int size) {
            return new ParcelableModel[size];
        }
    };

    // Getters omitted for brevity

    public static class Address implements Parcelable {
        private final String city;
        private final String street;

        public Address(String city, String street) {
            this.city = city;
            this.street = street;
        }

        protected Address(@NonNull Parcel in) {
            this.city = in.readString();
            this.street = in.readString();
        }

        @Override
        public void writeToParcel(@NonNull Parcel dest, int flags) {
            dest.writeString(city);
            dest.writeString(street);
        }

        @Override
        public int describeContents() {
            return 0;
        }

        public static final Creator<Address> CREATOR = new Creator<Address>() {
            @Override
            public Address createFromParcel(Parcel in) {
                return new Address(in);
            }

            @Override
            public Address[] newArray(int size) {
                return new Address[size];
            }
        };
    }
}
