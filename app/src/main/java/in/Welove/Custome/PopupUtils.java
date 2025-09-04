package in.Welove.Custome;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.PopupWindow;

import in.Welove.R;

public class PopupUtils {
    public static void showPopupWithAnimation(Activity activity) {
        View popupView = activity.getLayoutInflater().inflate(R.layout.popup_layout, null);
        final PopupWindow popupWindow = new PopupWindow(
                popupView,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
        );
        popupView.startAnimation(AnimationUtils.loadAnimation(activity, R.anim.popup_enter));
        popupWindow.showAtLocation(activity.findViewById(android.R.id.content), Gravity.CENTER, 10, 0);
        ImageView image = popupView.findViewById(R.id.imageView2);
        image.setOnClickListener(v -> popupWindow.dismiss());
    }
}

