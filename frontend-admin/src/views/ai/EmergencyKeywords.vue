<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "急症词库",
  "description": "患者提问命中急症词时优先返回警示，不调用大模型；可自动转人工工单。",
  "api": "/ai/emergency-keywords",
  "searchable": false,
  "columns": [
    {
      "prop": "keyword",
      "label": "关键词",
      "width": 160
    },
    {
      "prop": "categoryCode",
      "label": "分类",
      "width": 120
    },
    {
      "prop": "matchType",
      "label": "匹配方式",
      "width": 105
    },
    {
      "prop": "alertMessage",
      "label": "警示文案",
      "minWidth": 260
    },
    {
      "prop": "autoCreateTicket",
      "label": "自动建工单",
      "width": 105,
      "type": "bool"
    },
    {
      "prop": "enabled",
      "label": "启用",
      "width": 75,
      "type": "bool"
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
    }
  ],
  "formFields": [
    {
      "prop": "keyword",
      "label": "关键词",
      "required": true,
      "placeholder": "如：大出血、剧烈腹痛"
    },
    {
      "prop": "categoryCode",
      "label": "分类编码",
      "default": "bleeding"
    },
    {
      "prop": "matchType",
      "label": "匹配方式",
      "type": "select",
      "default": "CONTAINS",
      "options": [
        {
          "label": "包含匹配",
          "value": "CONTAINS"
        },
        {
          "label": "完全匹配",
          "value": "EXACT"
        },
        {
          "label": "正则匹配",
          "value": "REGEX"
        }
      ]
    },
    {
      "prop": "autoCreateTicket",
      "label": "自动建人工工单",
      "type": "switch",
      "default": 1
    },
    {
      "prop": "enabled",
      "label": "启用",
      "type": "switch",
      "default": 1
    },
    {
      "prop": "alertMessage",
      "label": "警示文案",
      "type": "textarea",
      "required": true,
      "span": 2,
      "placeholder": "如：您描述的情况可能属于急症，请立即前往急诊或拨打120。"
    }
  ],
  "actions": [
    {
      "label": "确认生效",
      "type": "success",
      "show": "ROW.configStatus !== \"CONFIRMED\"",
      "confirm": "确认该急症关键词生效？",
      "successMessage": "已确认生效",
      "request": {
        "method": "post",
        "url": "/ai/emergency-keywords/{id}/confirm"
      }
    }
  ]
}
</script>
