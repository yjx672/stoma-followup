<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "手术与造口",
  "description": "维护患者手术、造口类型与出院日期；出院日期变更会自动重算未完成随访计划。",
  "api": "/med/surgeries",
  "columns": [
    {
      "prop": "patientName",
      "label": "患者姓名",
      "width": 110
    },
    {
      "prop": "surgeryDate",
      "label": "手术日期",
      "width": 110,
      "type": "date"
    },
    {
      "prop": "surgeryName",
      "label": "手术名称",
      "minWidth": 160
    },
    {
      "prop": "stomaTypeCode",
      "label": "造口类型",
      "width": 120
    },
    {
      "prop": "stomaPosition",
      "label": "造口位置",
      "width": 110
    },
    {
      "prop": "diseaseCode",
      "label": "病种编码",
      "width": 140
    },
    {
      "prop": "dischargeDate",
      "label": "出院日期",
      "width": 110,
      "type": "date"
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 100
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
      "prop": "surgeryName",
      "label": "手术名称",
      "required": true,
      "default": "腹腔镜直肠癌根治术+预防性造口"
    },
    {
      "prop": "surgeryDate",
      "label": "手术日期",
      "type": "date",
      "required": true,
      "default": "TODAY"
    },
    {
      "prop": "dischargeDate",
      "label": "出院日期",
      "type": "date",
      "required": true,
      "default": "TODAY"
    },
    {
      "prop": "stomaTypeCode",
      "label": "造口类型",
      "type": "select",
      "required": true,
      "default": "COLOSTOMY",
      "options": [
        {
          "label": "结肠造口",
          "value": "COLOSTOMY"
        },
        {
          "label": "回肠造口",
          "value": "ILEOSTOMY"
        },
        {
          "label": "泌尿造口",
          "value": "UROSTOMY"
        }
      ]
    },
    {
      "prop": "stomaPosition",
      "label": "造口位置",
      "default": "左下腹"
    },
    {
      "prop": "diseaseCode",
      "label": "病种编码",
      "type": "select",
      "required": true,
      "default": "colorectal_cancer",
      "options": [
        {
          "label": "结直肠癌",
          "value": "colorectal_cancer"
        },
        {
          "label": "膀胱癌",
          "value": "bladder_cancer"
        },
        {
          "label": "其他",
          "value": "other"
        }
      ]
    },
    {
      "prop": "status",
      "label": "状态",
      "type": "select",
      "default": "SUBMITTED",
      "options": [
        {
          "label": "已提交",
          "value": "SUBMITTED"
        },
        {
          "label": "草稿",
          "value": "DRAFT"
        }
      ]
    },
    {
      "prop": "complicationNote",
      "label": "并发症备注",
      "type": "textarea",
      "span": 2
    },
    {
      "prop": "remark",
      "label": "备注",
      "type": "textarea",
      "span": 2
    }
  ]
}
</script>
