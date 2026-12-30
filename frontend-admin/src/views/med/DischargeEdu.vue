<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "出院宣教",
  "description": "记录患者出院前宣教内容，患者端确认后同步留痕。",
  "api": "/med/discharge-edu",
  "searchable": false,
  "editable": false,
  "createLabel": "新增宣教记录",
  "columns": [
    {
      "prop": "patientName",
      "label": "患者姓名",
      "width": 120
    },
    {
      "prop": "eduDate",
      "label": "宣教日期",
      "width": 115,
      "type": "date"
    },
    {
      "prop": "eduContent",
      "label": "宣教内容",
      "minWidth": 280
    },
    {
      "prop": "patientConfirmed",
      "label": "患者确认",
      "width": 95,
      "type": "bool"
    },
    {
      "prop": "confirmedAt",
      "label": "确认时间",
      "width": 160,
      "type": "datetime"
    },
    {
      "prop": "staffName",
      "label": "宣教医护",
      "width": 110
    }
  ],
  "formFields": [
    {
      "prop": "patientId",
      "label": "患者",
      "type": "patient",
      "required": true
    },
    {
      "prop": "eduDate",
      "label": "宣教日期",
      "type": "date",
      "default": "TODAY"
    },
    {
      "prop": "eduContent",
      "label": "宣教内容",
      "type": "textarea",
      "required": true,
      "span": 2,
      "placeholder": "填写出院后造口护理、饮食、复诊等宣教要点"
    }
  ]
}
</script>
