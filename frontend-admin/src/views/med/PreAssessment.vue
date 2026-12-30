<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "访前评估",
  "description": "记录患者访前自理能力、家庭支持与评估摘要。",
  "api": "/med/pre-assessments",
  "columns": [
    {
      "prop": "patientName",
      "label": "患者姓名",
      "width": 120
    },
    {
      "prop": "assessDate",
      "label": "评估日期",
      "width": 115,
      "type": "date"
    },
    {
      "prop": "selfCareLevel",
      "label": "自理程度",
      "width": 110
    },
    {
      "prop": "familySupport",
      "label": "家庭支持",
      "minWidth": 140
    },
    {
      "prop": "summary",
      "label": "评估摘要",
      "minWidth": 220
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 110,
      "formatter": null
    },
    {
      "prop": "staffName",
      "label": "记录医护",
      "width": 110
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
      "prop": "patientId",
      "label": "患者",
      "type": "patient",
      "required": true,
      "disabledOnEdit": true
    },
    {
      "prop": "assessDate",
      "label": "评估日期",
      "type": "date",
      "default": "TODAY"
    },
    {
      "prop": "selfCareLevel",
      "label": "自理程度",
      "type": "select",
      "options": [
        {
          "label": "完全自理",
          "value": "完全自理"
        },
        {
          "label": "部分依赖",
          "value": "部分依赖"
        },
        {
          "label": "完全依赖",
          "value": "完全依赖"
        }
      ]
    },
    {
      "prop": "familySupport",
      "label": "家庭支持",
      "placeholder": "如：配偶及子女轮流照护"
    },
    {
      "prop": "summary",
      "label": "评估摘要",
      "type": "textarea",
      "span": 2
    },
    {
      "prop": "status",
      "label": "状态",
      "type": "select",
      "default": "DRAFT",
      "options": [
        {
          "label": "草稿",
          "value": "DRAFT"
        },
        {
          "label": "已提交",
          "value": "SUBMITTED"
        }
      ]
    }
  ]
}
</script>
