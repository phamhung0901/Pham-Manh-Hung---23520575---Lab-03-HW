package com.example.lab3_hw;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.paging.LoadState;
import androidx.paging.PagingData;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.lab3_hw.adapter.GalleryAdapter;
import com.example.lab3_hw.databinding.FragmentFirstBinding;
import com.example.lab3_hw.ml.ImageAnalyzer;
import com.example.lab3_hw.model.ImageItem;
import com.example.lab3_hw.viewmodel.GalleryViewModel;

public class FirstFragment extends Fragment {

    private FragmentFirstBinding binding;
    private GalleryAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentFirstBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageAnalyzer analyzer = new ImageAnalyzer(requireContext());
        adapter = new GalleryAdapter(new GalleryAdapter.ImageDiffCallback(), analyzer);
        
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);

        GalleryViewModel viewModel = new ViewModelProvider(requireActivity()).get(GalleryViewModel.class);

        adapter.addLoadStateListener(loadStates -> {
            if (loadStates.getRefresh() instanceof LoadState.Loading) {
                binding.statusTextView.setVisibility(View.VISIBLE);
                binding.statusTextView.setText("Đang tải dữ liệu...");
            } else if (loadStates.getRefresh() instanceof LoadState.Error) {
                Throwable error = ((LoadState.Error) loadStates.getRefresh()).getError();
                binding.statusTextView.setVisibility(View.VISIBLE);
                binding.statusTextView.setText("Lỗi tải dữ liệu:\n" + error.getMessage());
            } else {
                boolean empty = adapter.getItemCount() == 0;
                binding.statusTextView.setVisibility(empty ? View.VISIBLE : View.GONE);
                if (empty) {
                    binding.statusTextView.setText("Không có dữ liệu. Kiểm tra API key hoặc kết nối mạng.");
                }
            }
            return null;
        });

        // Observe Paging Data using standard Observer interface
        viewModel.getPagingDataLiveData().observe(getViewLifecycleOwner(), new Observer<PagingData<ImageItem>>() {
            @Override
            public void onChanged(PagingData<ImageItem> pagingData) {
                adapter.submitData(getViewLifecycleOwner().getLifecycle(), pagingData);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
