package my.edu.um.fsktm.airdrop.model;

public interface Callback<T> {
    void onSuccess(T result);
    void onError(String message);
}
