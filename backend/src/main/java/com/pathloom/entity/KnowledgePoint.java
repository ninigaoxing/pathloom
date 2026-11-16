package com.pathloom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("knowledge_point")
public class KnowledgePoint {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;
    private String code;
    private String name;
    private String chapter;
    private String summary;
    private Integer difficulty;
    private Integer estMinutes;
    private Integer sortOrder;
}
