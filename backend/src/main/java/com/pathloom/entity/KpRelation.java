package com.pathloom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("kp_relation")
public class KpRelation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;
    private Long sourceId;
    private Long targetId;
    private String relationType;
}
