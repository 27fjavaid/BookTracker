package com.example.booktracker;

import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class BookAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int VIEW_TYPE_LIST = 0;
    public static final int VIEW_TYPE_GRID = 1;

    public interface OnBookClickListener {
        void onBookClick(Book book, int position);
    }

    private List<Book> books = new ArrayList<>();
    private boolean isGridMode = false;
    private OnBookClickListener listener;

    public void setBooks(List<Book> books, boolean isGridMode) {
        this.books = books != null ? books : new ArrayList<>();
        this.isGridMode = isGridMode;
        notifyDataSetChanged();
    }

    public void setOnBookClickListener(OnBookClickListener listener) {
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return isGridMode ? VIEW_TYPE_GRID : VIEW_TYPE_LIST;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_GRID) {
            View view = inflater.inflate(R.layout.item_book_grid, parent, false);
            return new GridViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_book_list, parent, false);
            return new ListViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Book book = books.get(position);
        if (holder instanceof GridViewHolder) {
            ((GridViewHolder) holder).bind(book);
        } else if (holder instanceof ListViewHolder) {
            ((ListViewHolder) holder).bind(book);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null && holder.getBindingAdapterPosition() != RecyclerView.NO_POSITION) {
                listener.onBookClick(book, holder.getBindingAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return books.size();
    }

    static class ListViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView listCoverCard;
        private final ImageView listCoverImageView;
        private final View listPlaceholderLayout;
        private final TextView listCoverInitials;
        private final TextView listBookTitle;
        private final TextView listBookAuthor;
        private final TextView listBookStatus;
        private final TextView listBookRating;

        ListViewHolder(@NonNull View itemView) {
            super(itemView);
            listCoverCard = itemView.findViewById(R.id.listCoverCard);
            listCoverImageView = itemView.findViewById(R.id.listCoverImageView);
            listPlaceholderLayout = itemView.findViewById(R.id.listPlaceholderLayout);
            listCoverInitials = itemView.findViewById(R.id.listCoverInitials);
            listBookTitle = itemView.findViewById(R.id.listBookTitle);
            listBookAuthor = itemView.findViewById(R.id.listBookAuthor);
            listBookStatus = itemView.findViewById(R.id.listBookStatus);
            listBookRating = itemView.findViewById(R.id.listBookRating);
        }

        void bind(Book book) {
            listBookTitle.setText(book.getTitle());
            listBookAuthor.setText(book.getAuthor());
            listBookStatus.setText(book.getStatusOrProgress());

            if (listCoverCard != null) {
                listCoverCard.setCardBackgroundColor(book.getCoverColor());
            }
            if (listCoverInitials != null) {
                listCoverInitials.setText(getInitials(book.getTitle()));
            }

            if (book.getCoverUrl() != null && !book.getCoverUrl().trim().isEmpty() && listCoverImageView != null) {
                listCoverImageView.setVisibility(View.VISIBLE);
                if (listPlaceholderLayout != null) {
                    listPlaceholderLayout.setVisibility(View.GONE);
                }

                GlideUrl glideUrl = new GlideUrl(book.getCoverUrl(), new LazyHeaders.Builder()
                        .addHeader("User-Agent", "BookTrackerApp/1.0")
                        .build());

                Glide.with(itemView.getContext())
                        .load(glideUrl)
                        .listener(new RequestListener<Drawable>() {
                            @Override
                            public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                                if (listCoverImageView != null) {
                                    listCoverImageView.setVisibility(View.GONE);
                                }
                                if (listPlaceholderLayout != null) {
                                    listPlaceholderLayout.setVisibility(View.VISIBLE);
                                }
                                return false;
                            }

                            @Override
                            public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                                return false;
                            }
                        })
                        .into(listCoverImageView);
            } else {
                if (listCoverImageView != null) {
                    Glide.with(itemView.getContext()).clear(listCoverImageView);
                    listCoverImageView.setVisibility(View.GONE);
                }
                if (listPlaceholderLayout != null) {
                    listPlaceholderLayout.setVisibility(View.VISIBLE);
                }
            }

            String rating = book.getRating();
            if (rating != null && !rating.trim().isEmpty() && rating.contains("★") && !"TBR".equalsIgnoreCase(rating)) {
                listBookRating.setText(rating);
                listBookRating.setVisibility(View.VISIBLE);
            } else {
                listBookRating.setVisibility(View.GONE);
            }
        }

        private String getInitials(String title) {
            if (title == null || title.isEmpty()) return "";
            String[] words = title.split("\\s+");
            if (words.length >= 2) {
                return ("" + words[0].charAt(0) + words[1].charAt(0)).toUpperCase();
            } else if (words[0].length() >= 2) {
                return words[0].substring(0, 2).toUpperCase();
            }
            return words[0].toUpperCase();
        }
    }

    static class GridViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView bookCardView;
        private final TextView gridBookTitle;

        GridViewHolder(@NonNull View itemView) {
            super(itemView);
            bookCardView = itemView.findViewById(R.id.bookCardView);
            gridBookTitle = itemView.findViewById(R.id.gridBookTitle);
        }

        void bind(Book book) {
            bookCardView.setCardBackgroundColor(book.getCoverColor());
            gridBookTitle.setText(book.getTitle());
        }
    }
}
