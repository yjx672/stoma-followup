<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "AI 知识库",
  "description": "院内造口健康宣教知识文档，仅“已发布 + 已确认”的文档参与智能问答检索。",
  "api": "/ai/knowledge",
  "filters": [
    {
      "prop": "publishStatus",
      "label": "发布状态",
      "options": [
        {
          "label": "草稿",
          "value": "DRAFT"
        },
        {
          "label": "已发布",
          "value": "PUBLISHED"
        },
        {
          "label": "已下线",
          "value": "OFFLINE"
        }
      ]
    }
  ],
  "columns": [
    {
      "prop": "docTitle",
      "label": "文档标题",
      "minWidth": 210
    },
    {
      "prop": "categoryCode",
      "label": "分类",
      "width": 110
    },
    {
      "prop": "keywords",
      "label": "检索关键词",
      "minWidth": 180
    },
    {
      "prop": "publishStatus",
      "label": "发布状态",
      "width": 100
    },
    {
      "prop": "configStatus",
      "label": "配置状态",
      "width": 125
    },
    {
      "prop": "version",
      "label": "版本",
      "width": 70
    },
    {
      "prop": "effectiveDate",
      "label": "生效日期",
      "width": 110,
      "type": "date"
    },
    {
      "prop": "updateTime",
      "label": "更新时间",
      "width": 160,
      "type": "datetime"
    }
  ],
  "formFields": [
    {
      "prop": "docTitle",
      "label": "文档标题",
      "required": true,
      "span": 2
    },
    {
      "prop": "categoryCode",
      "label": "分类编码",
      "default": "stoma_care"
    },
    {
      "prop": "keywords",
      "label": "检索关键词",
      "placeholder": "多个关键词用逗号分隔"
    },
    {
      "prop": "sourceEduId",
      "label": "来源宣教ID",
      "type": "number"
    },
    {
      "prop": "publishStatus",
      "label": "发布状态",
      "type": "select",
      "default": "PUBLISHED",
      "options": [
        {
          "label": "已发布（同时确认生效）",
          "value": "PUBLISHED"
        },
        {
          "label": "草稿",
          "value": "DRAFT"
        },
        {
          "label": "已下线",
          "value": "OFFLINE"
        }
      ]
    },
    {
      "prop": "content",
      "label": "文档内容",
      "type": "textarea",
      "required": true,
      "span": 2,
      "placeholder": "填写循证护理知识内容，供智能问答检索引用"
    }
  ]
}
</script>
