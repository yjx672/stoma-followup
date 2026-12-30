<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "健康宣教",
  "description": "维护患者端健康宣教文章，发布后患者可见。",
  "api": "/edu/articles",
  "columns": [
    {
      "prop": "title",
      "label": "标题",
      "minWidth": 220
    },
    {
      "prop": "categoryCode",
      "label": "分类",
      "width": 110
    },
    {
      "prop": "summary",
      "label": "摘要",
      "minWidth": 240
    },
    {
      "prop": "publishStatus",
      "label": "发布状态",
      "width": 110
    },
    {
      "prop": "publishedAt",
      "label": "发布时间",
      "width": 160,
      "type": "datetime"
    },
    {
      "prop": "createTime",
      "label": "创建时间",
      "width": 160,
      "type": "datetime"
    }
  ],
  "formFields": [
    {
      "prop": "title",
      "label": "文章标题",
      "required": true,
      "span": 2
    },
    {
      "prop": "categoryCode",
      "label": "分类编码",
      "type": "select",
      "default": "daily_care",
      "options": [
        {
          "label": "日常护理",
          "value": "daily_care"
        },
        {
          "label": "饮食指导",
          "value": "diet"
        },
        {
          "label": "并发症预防",
          "value": "complication"
        },
        {
          "label": "心理支持",
          "value": "psychology"
        },
        {
          "label": "复诊指导",
          "value": "revisit"
        }
      ]
    },
    {
      "prop": "coverFileId",
      "label": "封面文件ID",
      "type": "number"
    },
    {
      "prop": "summary",
      "label": "摘要",
      "type": "textarea",
      "span": 2
    },
    {
      "prop": "contentHtml",
      "label": "正文内容",
      "type": "textarea",
      "required": true,
      "span": 2,
      "placeholder": "支持 HTML 或纯文本正文"
    }
  ],
  "actions": [
    {
      "label": "发布",
      "type": "success",
      "show": "ROW.publishStatus !== \"PUBLISHED\"",
      "confirm": "确认发布该宣教文章？发布后患者端可见。",
      "successMessage": "发布成功",
      "request": {
        "method": "post",
        "url": "/edu/articles/{id}/publish",
        "data": {
          "publish": true
        }
      }
    }
  ]
}
</script>
