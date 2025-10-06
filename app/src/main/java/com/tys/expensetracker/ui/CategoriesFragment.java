package com.tys.expensetracker.ui;
import android.os.Bundle; import android.view.*; import android.widget.*; import androidx.annotation.*; import androidx.fragment.app.Fragment; import androidx.recyclerview.widget.*;
import com.tys.expensetracker.R; import com.tys.expensetracker.api.*; import com.tys.expensetracker.model.Models.*; import java.util.*; import retrofit2.*;


public class CategoriesFragment extends Fragment {
    ApiService api; RecyclerView rv; CatAdapter adapter; View btnAdd; List<Category> data=new ArrayList<>();
    @Nullable @Override public View onCreateView(@NonNull LayoutInflater inf,@Nullable ViewGroup c,@Nullable Bundle b){
        View v=inf.inflate(R.layout.fragment_categories,c,false);
        rv=v.findViewById(R.id.rvCats); btnAdd=v.findViewById(R.id.btnAddCat);
        rv.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter=new CatAdapter(data, new CatAdapter.Listener(){
            @Override public void onEdit(Category cat){ showDialog(cat); }
            @Override public void onDelete(Category cat){ del(cat.id); }
        });
        rv.setAdapter(adapter);
        api=ApiClient.get(requireContext()).create(ApiService.class);
        btnAdd.setOnClickListener(x-> showDialog(null));
        load(); return v;
    }
    @Override public void onResume(){ super.onResume(); load(); }
    void load(){ api.categories().enqueue(new Callback<BaseRes<List<Category>>>(){
        @Override public void onResponse(Call<BaseRes<List<Category>>> call, Response<BaseRes<List<Category>>> r) {
            if (r.isSuccessful() && r.body()!=null && r.body().ok && r.body().data!=null) {
                data.clear(); data.addAll(r.body().data); adapter.notifyDataSetChanged();
            } else {
                String msg = (r.body()!=null && r.body().error!=null && !r.body().error.isEmpty())
                        ? r.body().error : ("Không tải được danh mục (code=" + r.code() + ")");
                Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                android.util.Log.d("CAT_DEBUG", "code=" + r.code() + ", ok=" + (r.body()!=null && r.body().ok));
            }
        }
        @Override public void onFailure(Call<BaseRes<List<Category>>> call, Throwable t){ Toast.makeText(getContext(),"Lỗi mạng",Toast.LENGTH_SHORT).show(); }
    }); }
    void del(int id){ api.deleteCategory(id).enqueue(new Callback<BaseRes<Object>>(){
        @Override public void onResponse(Call<BaseRes<Object>> call, Response<BaseRes<Object>> r){ load(); }
        @Override public void onFailure(Call<BaseRes<Object>> call, Throwable t){ Toast.makeText(getContext(),"Xóa lỗi",Toast.LENGTH_SHORT).show(); }
    }); }
    void showDialog(Category cat){
        LinearLayout L=new LinearLayout(getContext()); L.setOrientation(LinearLayout.VERTICAL); L.setPadding(32,32,32,0);
        EditText etName=new EditText(getContext()); etName.setHint("Tên danh mục");
        Spinner spType=new Spinner(getContext()); ArrayAdapter<String> ad=new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, new String[]{"income","expense"}); ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); spType.setAdapter(ad);
        if(cat!=null){ etName.setText(cat.name); spType.setSelection("income".equals(cat.type)?0:1); }
        L.addView(etName); L.addView(spType);
        new android.app.AlertDialog.Builder(getContext()).setTitle(cat==null?"Thêm danh mục":"Sửa danh mục").setView(L)
                .setPositiveButton("Lưu",(d,w)->{
                    Category body=new Category(); body.name=etName.getText().toString().trim(); body.type=spType.getSelectedItem().toString();
                    if(body.name.isEmpty()){ Toast.makeText(getContext(),"Nhập tên",Toast.LENGTH_SHORT).show(); return; }
                    if(cat==null){ api.createCategory(body).enqueue(cb()); } else { body.id=cat.id; api.updateCategory(body).enqueue(cb()); }
                }).setNegativeButton("Hủy",null).show();
    }
    Callback<BaseRes<Object>> cb(){ return new Callback<BaseRes<Object>>(){
        @Override public void onResponse(Call<BaseRes<Object>> call, Response<BaseRes<Object>> r){ load(); }
        @Override public void onFailure(Call<BaseRes<Object>> call, Throwable t){ Toast.makeText(getContext(),"Lưu lỗi",Toast.LENGTH_SHORT).show(); }
    }; }


    static class CatAdapter extends RecyclerView.Adapter<CatVH>{
        interface Listener{ void onEdit(Category c); void onDelete(Category c);} Listener lis; List<Category> items; CatAdapter(List<Category>d,Listener l){items=d;lis=l;}
        @NonNull @Override public CatVH onCreateViewHolder(@NonNull ViewGroup p,int v){ View v1=LayoutInflater.from(p.getContext()).inflate(R.layout.item_category,p,false); return new CatVH(v1);}
        @Override public void onBindViewHolder(@NonNull CatVH h,int i){ Category c=items.get(i); h.tvName.setText(c.name); h.tvType.setText(c.type); h.btnEdit.setOnClickListener(v-> lis.onEdit(c)); h.btnDel.setOnClickListener(v-> lis.onDelete(c)); }
        @Override public int getItemCount(){ return items.size(); }
    }
    static class CatVH extends RecyclerView.ViewHolder{
        TextView tvName,tvType; Button btnEdit,btnDel; CatVH(@NonNull View v){ super(v); tvName=v.findViewById(R.id.tvName); tvType=v.findViewById(R.id.tvType); btnEdit=v.findViewById(R.id.btnEdit); btnDel=v.findViewById(R.id.btnDel);} }
}