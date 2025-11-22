package com.yupi.yuaicodemother.model.entity.table;

import com.mybatisflex.core.query.QueryColumn;
import com.mybatisflex.core.table.TableDef;

/**
 * AppImage 表定义
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public class AppImageTableDef extends TableDef {

    public static final AppImageTableDef APP_IMAGE = new AppImageTableDef();

    /**
     * id
     */
    public final QueryColumn ID = new QueryColumn(this, "id");

    /**
     * 应用 id
     */
    public final QueryColumn APP_ID = new QueryColumn(this, "app_id");

    /**
     * 用户 id
     */
    public final QueryColumn USER_ID = new QueryColumn(this, "user_id");

    /**
     * 图片名称
     */
    public final QueryColumn IMAGE_NAME = new QueryColumn(this, "image_name");

    /**
     * 图片路径
     */
    public final QueryColumn IMAGE_PATH = new QueryColumn(this, "image_path");

    /**
     * 图片URL
     */
    public final QueryColumn IMAGE_URL = new QueryColumn(this, "image_url");

    /**
     * 图片大小（字节）
     */
    public final QueryColumn IMAGE_SIZE = new QueryColumn(this, "image_size");

    /**
     * 图片类型
     */
    public final QueryColumn IMAGE_TYPE = new QueryColumn(this, "image_type");

    /**
     * 图片描述
     */
    public final QueryColumn DESCRIPTION = new QueryColumn(this, "description");

    /**
     * 创建时间
     */
    public final QueryColumn CREATE_TIME = new QueryColumn(this, "create_time");

    /**
     * 更新时间
     */
    public final QueryColumn UPDATE_TIME = new QueryColumn(this, "update_time");

    /**
     * 是否删除
     */
    public final QueryColumn IS_DELETE = new QueryColumn(this, "is_delete");

    /**
     * 所有字段
     */
    public final QueryColumn ALL_COLUMNS = new QueryColumn(this, "*");

    public AppImageTableDef() {
        super("", "app_image");
    }

    private AppImageTableDef(String schema, String name, String alisa) {
        super(schema, name, alisa);
    }

    @Override
    public AppImageTableDef as(String alias) {
        return new AppImageTableDef("", "app_image", alias);
    }
}
