package com.example.booktracker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

public class WoodenBookcaseItemDecoration extends RecyclerView.ItemDecoration {

    private final Paint plankPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wallPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wallInnerShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int wallWidthPx;
    private final int shelfPlankHeightPx;
    private final int shadowLipHeightPx;
    private boolean isGridMode = false;

    public WoodenBookcaseItemDecoration(@NonNull Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        wallWidthPx = Math.round(14 * density);
        shelfPlankHeightPx = Math.round(8 * density);
        shadowLipHeightPx = Math.round(5 * density);

        // Wooden shelf plank (#8B5A2B)
        plankPaint.setColor(0xFF8B5A2B);
        plankPaint.setStyle(Paint.Style.FILL);

        // Top highlight line (#A6723D)
        highlightPaint.setColor(0xFFA6723D);
        highlightPaint.setStyle(Paint.Style.FILL);

        // Bottom shadow lip (#5C3A21)
        shadowPaint.setColor(0xFF5C3A21);
        shadowPaint.setStyle(Paint.Style.FILL);

        // Side walls (#7A4E24)
        wallPaint.setColor(0xFF7A4E24);
        wallPaint.setStyle(Paint.Style.FILL);

        // Inner shadow edge on walls (#5C3A21)
        wallInnerShadowPaint.setColor(0xFF5C3A21);
        wallInnerShadowPaint.setStyle(Paint.Style.FILL);
    }

    public void setGridMode(boolean gridMode) {
        this.isGridMode = gridMode;
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (!isGridMode) {
            outRect.set(0, 0, 0, 0);
            return;
        }

        int position = parent.getChildAdapterPosition(view);
        if (position == RecyclerView.NO_POSITION) return;

        int column = position % 6;
        int left = (column == 0) ? wallWidthPx + 2 : 2;
        int right = (column == 5) ? wallWidthPx + 2 : 2;
        int top = 8;
        int bottom = shelfPlankHeightPx + shadowLipHeightPx + 4;

        outRect.set(left, top, right, bottom);
    }

    @Override
    public void onDrawOver(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (!isGridMode) return;

        int childCount = parent.getChildCount();
        if (childCount == 0) return;

        int parentWidth = parent.getWidth();
        int parentHeight = parent.getHeight();

        // 1. Draw Wooden Left and Right Side Walls
        c.drawRect(0, 0, wallWidthPx, parentHeight, wallPaint);
        c.drawRect(wallWidthPx - 3, 0, wallWidthPx, parentHeight, wallInnerShadowPaint);

        c.drawRect(parentWidth - wallWidthPx, 0, parentWidth, parentHeight, wallPaint);
        c.drawRect(parentWidth - wallWidthPx, 0, parentWidth - wallWidthPx + 3, parentHeight, wallInnerShadowPaint);

        // 2. Draw Wooden Shelves directly underneath every row of 6 spines
        int lastRowIndex = -1;
        int maxBottomInRow = 0;

        for (int i = 0; i < childCount; i++) {
            View child = parent.getChildAt(i);
            int adapterPos = parent.getChildAdapterPosition(child);
            if (adapterPos == RecyclerView.NO_POSITION) continue;

            int rowIndex = adapterPos / 6;
            if (rowIndex != lastRowIndex && lastRowIndex != -1) {
                drawShelf(c, parentWidth, maxBottomInRow);
                maxBottomInRow = 0;
            }
            lastRowIndex = rowIndex;
            if (child.getBottom() > maxBottomInRow) {
                maxBottomInRow = child.getBottom();
            }
        }

        if (lastRowIndex != -1 && maxBottomInRow > 0) {
            drawShelf(c, parentWidth, maxBottomInRow);
        }
    }

    private void drawShelf(Canvas c, int parentWidth, int rowBottom) {
        int plankTop = rowBottom + 1;
        int plankBottom = plankTop + shelfPlankHeightPx;
        int shadowBottom = plankBottom + shadowLipHeightPx;

        // Warm wooden shelf plank (#8B5A2B)
        c.drawRect(wallWidthPx, plankTop, parentWidth - wallWidthPx, plankBottom, plankPaint);

        // Top highlight line (#A6723D)
        c.drawRect(wallWidthPx, plankTop, parentWidth - wallWidthPx, plankTop + 3, highlightPaint);

        // Bottom shadow lip (#5C3A21)
        c.drawRect(wallWidthPx, plankBottom, parentWidth - wallWidthPx, shadowBottom, shadowPaint);
    }
}
