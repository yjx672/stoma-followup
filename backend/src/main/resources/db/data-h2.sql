-- H2 演示数据（与 MySQL 演示数据一致，自造虚构数据）
INSERT INTO org_hospital (id, hospital_code, hospital_name, level_name, status) VALUES
  (1, 'CQUFMH', '重庆医科大学附属第一医院', '三级甲等', 1);

INSERT INTO org_department (id, hospital_id, dept_code, dept_name, is_pilot, status) VALUES
  (1, 1, 'GSWK', '胃肠外科/造口门诊', 1, 1);

INSERT INTO sys_role (id, role_code, role_name, data_scope, status) VALUES
  (1, 'PATIENT', '患者', 'SELF', 1),
  (2, 'MEDICAL', '医护人员', 'ASSIGNED', 1),
  (3, 'DEPT_ADMIN', '科室负责人', 'DEPT', 1);

INSERT INTO sys_user (id, username, password_hash, user_type, display_name, phone_masked, hospital_id, dept_id, status, pwd_must_change, token_version) VALUES
  (1, 'admin', '$2b$10$xUoT8WBlRVOQNAFpa9Pnru5Ty0Z1t3lMS6mdm9mIwOtL64j3wR5qK', 'STAFF', '陈敏护士长', '138****0001', 1, 1, 'ACTIVE', 0, 1),
  (2, 'doctor', '$2b$10$zcE9R1ZuOTyNAd/mLLqIU.I6/d6RpRgtSpyCseQtk3vbSilqRWl46', 'STAFF', '李婷治疗师', '138****0002', 1, 1, 'ACTIVE', 1, 1);

INSERT INTO sys_user_role (id, user_id, role_id) VALUES
  (1, 1, 3),
  (2, 2, 2);

INSERT INTO org_staff_profile (id, user_id, hospital_id, dept_id, staff_no, real_name, staff_position, title, phone_masked, work_status) VALUES
  (1, 1, 1, 1, 'A001', '陈敏护士长', 'DEPT_HEAD', '副主任护师', '138****0001', 1),
  (2, 2, 1, 1, 'M001', '李婷治疗师', 'STOMA_THERAPIST', '主管护师', '138****0002', 1);

INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, route_path, component, perm_code, sort_order, visible) VALUES
  (1, 0, '待办工作台', 'MENU', '/workbench', 'workbench/WorkbenchView', 'dashboard:view', 1, 1),
  (2, 0, '患者与绑定', 'DIR', '/bind', NULL, NULL, 2, 1),
  (3, 2, '患者档案', 'MENU', '/bind/patients', 'bind/PatientList', 'patient:view', 1, 1),
  (4, 2, '绑定码与记录', 'MENU', '/bind/codes', 'bind/BindCode', 'bind:manage', 2, 1),
  (5, 2, '绑定留痕', 'MENU', '/bind/logs', 'bind/BindLogs', 'bind:logs', 3, 1),
  (6, 0, '医疗信息', 'DIR', '/med', NULL, NULL, 3, 1),
  (7, 6, '访前评估', 'MENU', '/med/pre-assessments', 'med/PreAssessment', 'med:pre', 1, 1),
  (8, 6, '手术与造口', 'MENU', '/med/surgeries', 'med/SurgeryRecord', 'med:surgery', 2, 1),
  (9, 6, '出院宣教', 'MENU', '/med/discharge-edu', 'med/DischargeEdu', 'med:edu', 3, 1),
  (10, 0, '量表与模板', 'DIR', '/scale', NULL, NULL, 4, 1),
  (11, 10, '量表配置', 'MENU', '/scale/scales', 'scale/ScaleManage', 'scale:manage', 1, 1),
  (12, 10, '随访模板', 'MENU', '/scale/templates', 'scale/TemplateManage', 'template:manage', 2, 1),
  (13, 0, '随访管理', 'DIR', '/follow-plan', NULL, NULL, 5, 1),
  (14, 13, '随访计划', 'MENU', '/plan/plans', 'plan/PlanList', 'plan:view', 1, 1),
  (15, 13, '随访执行', 'MENU', '/follow/todos', 'follow/TodoList', 'follow:todo', 2, 1),
  (16, 13, '随访记录', 'MENU', '/follow/records', 'follow/RecordList', 'follow:record', 3, 1),
  (17, 0, '健康宣教', 'MENU', '/edu/articles', 'edu/ArticleManage', 'edu:manage', 6, 1),
  (18, 0, '智能问答', 'DIR', '/ai', NULL, NULL, 7, 1),
  (19, 18, 'AI 知识库', 'MENU', '/ai/knowledge', 'ai/KnowledgeManage', 'ai:knowledge', 1, 1),
  (20, 18, '提示词模板', 'MENU', '/ai/prompts', 'ai/PromptManage', 'ai:prompt', 2, 1),
  (21, 18, '急症词库', 'MENU', '/ai/emergency', 'ai/EmergencyKeywords', 'ai:emergency', 3, 1),
  (22, 18, '问答记录', 'MENU', '/ai/qa-records', 'ai/QaRecords', 'ai:qa', 4, 1),
  (23, 0, '人工咨询', 'DIR', '/human', NULL, NULL, 8, 1),
  (24, 23, '工单池', 'MENU', '/human/tickets', 'human/TicketPool', 'human:ticket', 1, 1),
  (25, 23, '时效与排班', 'MENU', '/human/rules', 'human/WorkRules', 'human:rule', 2, 1),
  (26, 0, '公益活动', 'MENU', '/act/activities', 'act/ActivityManage', 'act:manage', 9, 1),
  (27, 0, '满意度调查', 'MENU', '/survey/summary', 'survey/SurveySummary', 'survey:summary', 10, 1),
  (28, 0, '康复报告与统计', 'MENU', '/report/reports', 'report/ReportCenter', 'report:view', 11, 1),
  (29, 0, '审批与注销', 'DIR', '/flow', NULL, NULL, 12, 1),
  (30, 29, '审批待办', 'MENU', '/flow/todos', 'flow/ApprovalTodos', 'flow:todo', 1, 1),
  (31, 29, '注销申请', 'MENU', '/flow/cancellations', 'flow/CancellationList', 'flow:cancel', 2, 1),
  (32, 29, '审批流配置', 'MENU', '/flow/defs', 'flow/FlowDefs', 'flow:def', 3, 1),
  (33, 0, '系统管理', 'DIR', '/system', NULL, NULL, 13, 1),
  (34, 33, '用户管理', 'MENU', '/adm/users', 'adm/UserManage', 'adm:user', 1, 1),
  (35, 33, '角色管理', 'MENU', '/adm/roles', 'adm/RoleManage', 'adm:role', 2, 1),
  (36, 33, '菜单权限', 'MENU', '/adm/menus', 'adm/MenuTree', 'adm:menu', 3, 1),
  (37, 33, '数据字典', 'MENU', '/adm/dicts', 'adm/DictManage', 'adm:dict', 4, 1),
  (38, 33, '操作日志', 'MENU', '/adm/logs', 'adm/OperLogs', 'adm:log', 5, 1),
  (39, 33, '医院管理', 'MENU', '/org/hospitals', 'org/HospitalManage', 'org:hospital', 6, 1),
  (40, 33, '科室管理', 'MENU', '/org/departments', 'org/DepartmentManage', 'org:dept', 7, 1),
  (41, 33, '医护档案', 'MENU', '/org/staff', 'org/StaffManage', 'org:staff', 8, 1);

INSERT INTO sys_role_menu (id, role_id, menu_id) VALUES
  (1, 3, 1),
  (2, 3, 2),
  (3, 3, 3),
  (4, 3, 4),
  (5, 3, 5),
  (6, 3, 6),
  (7, 3, 7),
  (8, 3, 8),
  (9, 3, 9),
  (10, 3, 10),
  (11, 3, 11),
  (12, 3, 12),
  (13, 3, 13),
  (14, 3, 14),
  (15, 3, 15),
  (16, 3, 16),
  (17, 3, 17),
  (18, 3, 18),
  (19, 3, 19),
  (20, 3, 20),
  (21, 3, 21),
  (22, 3, 22),
  (23, 3, 23),
  (24, 3, 24),
  (25, 3, 25),
  (26, 3, 26),
  (27, 3, 27),
  (28, 3, 28),
  (29, 3, 29),
  (30, 3, 30),
  (31, 3, 31),
  (32, 3, 32),
  (33, 3, 33),
  (34, 3, 34),
  (35, 3, 35),
  (36, 3, 36),
  (37, 3, 37),
  (38, 3, 38),
  (39, 3, 39),
  (40, 3, 40),
  (41, 3, 41),
  (42, 2, 1),
  (43, 2, 2),
  (44, 2, 3),
  (45, 2, 4),
  (46, 2, 5),
  (47, 2, 6),
  (48, 2, 7),
  (49, 2, 8),
  (50, 2, 9),
  (51, 2, 10),
  (52, 2, 11),
  (53, 2, 12),
  (54, 2, 13),
  (55, 2, 14),
  (56, 2, 15),
  (57, 2, 16),
  (58, 2, 17),
  (59, 2, 18),
  (60, 2, 19),
  (61, 2, 20),
  (62, 2, 21),
  (63, 2, 22),
  (64, 2, 23),
  (65, 2, 24),
  (66, 2, 25),
  (67, 2, 26),
  (68, 2, 27),
  (69, 2, 28),
  (70, 2, 29);

INSERT INTO sys_dict_type (id, dict_code, dict_name, status) VALUES
  (1, 'disease_type', '病种类型', 1),
  (2, 'stoma_type', '造口类型', 1),
  (3, 'follow_method', '随访方式', 1),
  (4, 'edu_category', '宣教分类', 1),
  (5, 'emergency_category', '急症分类', 1),
  (6, 'self_care_level', '自理能力', 1),
  (7, 'family_support', '家庭支持', 1),
  (8, 'activity_status', '活动状态', 1);

INSERT INTO sys_dict_item (id, dict_type_id, dict_code, item_value, item_label, sort_order, status) VALUES
  (1, 1, 'disease_type', 'colorectal_cancer', '结直肠癌', 1, 1),
  (2, 1, 'disease_type', 'rectal_cancer', '直肠癌', 2, 1),
  (3, 1, 'disease_type', 'enterostomy', '肠造口相关疾病', 3, 1),
  (4, 1, 'disease_type', 'other', '其他', 4, 1),
  (5, 2, 'stoma_type', 'colostomy', '结肠造口', 1, 1),
  (6, 2, 'stoma_type', 'ileostomy', '回肠造口', 2, 1),
  (7, 2, 'stoma_type', 'urostomy', '尿路造口', 3, 1),
  (8, 3, 'follow_method', 'ONLINE', '网络随访', 1, 1),
  (9, 3, 'follow_method', 'PHONE', '电话随访', 2, 1),
  (10, 3, 'follow_method', 'OFFLINE', '门诊随访', 3, 1),
  (11, 4, 'edu_category', 'care', '造口护理', 1, 1),
  (12, 4, 'edu_category', 'diet', '饮食指导', 2, 1),
  (13, 4, 'edu_category', 'psychology', '心理支持', 3, 1),
  (14, 4, 'edu_category', 'complication', '并发症识别', 4, 1),
  (15, 5, 'emergency_category', 'bleeding', '出血', 1, 1),
  (16, 5, 'emergency_category', 'pain', '剧烈腹痛', 2, 1),
  (17, 5, 'emergency_category', 'syncope', '晕厥', 3, 1),
  (18, 5, 'emergency_category', 'stoma', '造口异常', 4, 1),
  (19, 6, 'self_care_level', 'HIGH', '完全自理', 1, 1),
  (20, 6, 'self_care_level', 'MEDIUM', '部分依赖', 2, 1),
  (21, 6, 'self_care_level', 'LOW', '完全依赖', 3, 1),
  (22, 7, 'family_support', 'GOOD', '良好', 1, 1),
  (23, 7, 'family_support', 'FAIR', '一般', 2, 1),
  (24, 7, 'family_support', 'POOR', '欠缺', 3, 1),
  (25, 8, 'activity_status', 'DRAFT', '草稿', 1, 1),
  (26, 8, 'activity_status', 'PUBLISHED', '已发布', 2, 1),
  (27, 8, 'activity_status', 'FULL', '已满额', 3, 1),
  (28, 8, 'activity_status', 'CANCELLED', '已取消', 4, 1),
  (29, 8, 'activity_status', 'ENDED', '已结束', 5, 1);

INSERT INTO scale (id, hospital_id, dept_id, scale_code, scale_name, description, total_score_max, disclaimer_text, config_status, version) VALUES
  (1, 1, 1, 'SELF_CARE', '造口自我护理能力量表（课堂示例）', '评估患者造口自我护理掌握情况，共2题，0-3分计分。', 6, '本量表仅用于健康管理参考，不作诊疗依据。', 'PENDING_CONFIRM', 1),
  (2, 1, 1, 'OAI', '造口适应量表（OAI 示例）', '评估患者造口适应水平，共10题，0-3分计分。', 40, '本量表仅用于健康管理参考，不作诊疗依据。', 'PENDING_CONFIRM', 1),
  (3, 1, 1, 'HADS', '情绪状态筛查量表（HADS 示例）', '情绪状态筛查示例，共7题，0-3分计分。', 21, '本量表仅用于健康管理参考，不作诊断依据。', 'PENDING_CONFIRM', 1);

INSERT INTO scale_item (id, scale_id, dimension_code, dimension_name, item_no, question_text, question_type, required_flag, config_status, version) VALUES
  (1, 1, 'SELF', '自我护理', 1, '我能独立完成造口袋的更换。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (2, 1, 'SELF', '自我护理', 2, '我了解造口周围皮肤的观察要点。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (3, 2, 'ADJUST', '造口适应', 1, '我能够逐渐适应造口带来的生活变化（条目1）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (4, 2, 'ADJUST', '造口适应', 2, '我能够逐渐适应造口带来的生活变化（条目2）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (5, 2, 'ADJUST', '造口适应', 3, '我能够逐渐适应造口带来的生活变化（条目3）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (6, 2, 'ADJUST', '造口适应', 4, '我能够逐渐适应造口带来的生活变化（条目4）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (7, 2, 'ADJUST', '造口适应', 5, '我能够逐渐适应造口带来的生活变化（条目5）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (8, 2, 'ADJUST', '造口适应', 6, '我能够逐渐适应造口带来的生活变化（条目6）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (9, 2, 'ADJUST', '造口适应', 7, '我能够逐渐适应造口带来的生活变化（条目7）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (10, 2, 'ADJUST', '造口适应', 8, '我能够逐渐适应造口带来的生活变化（条目8）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (11, 2, 'ADJUST', '造口适应', 9, '我能够逐渐适应造口带来的生活变化（条目9）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (12, 2, 'ADJUST', '造口适应', 10, '我能够逐渐适应造口带来的生活变化（条目10）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (13, 3, 'MOOD', '情绪状态', 1, '我最近能够保持相对平稳的情绪状态（条目1）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (14, 3, 'MOOD', '情绪状态', 2, '我最近能够保持相对平稳的情绪状态（条目2）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (15, 3, 'MOOD', '情绪状态', 3, '我最近能够保持相对平稳的情绪状态（条目3）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (16, 3, 'MOOD', '情绪状态', 4, '我最近能够保持相对平稳的情绪状态（条目4）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (17, 3, 'MOOD', '情绪状态', 5, '我最近能够保持相对平稳的情绪状态（条目5）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (18, 3, 'MOOD', '情绪状态', 6, '我最近能够保持相对平稳的情绪状态（条目6）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1),
  (19, 3, 'MOOD', '情绪状态', 7, '我最近能够保持相对平稳的情绪状态（条目7）。', 'SINGLE', 1, 'PENDING_CONFIRM', 1);

INSERT INTO scale_option (id, scale_id, scale_item_id, option_code, option_text, score, sort_order, config_status, version) VALUES
  (1, 1, 1, 'A', '完全做不到', 0, 1, 'PENDING_CONFIRM', 1),
  (2, 1, 1, 'B', '需要很大帮助', 1, 2, 'PENDING_CONFIRM', 1),
  (3, 1, 1, 'C', '需要少量帮助', 2, 3, 'PENDING_CONFIRM', 1),
  (4, 1, 1, 'D', '能独立完成', 3, 4, 'PENDING_CONFIRM', 1),
  (5, 1, 2, 'A', '完全做不到', 0, 1, 'PENDING_CONFIRM', 1),
  (6, 1, 2, 'B', '需要很大帮助', 1, 2, 'PENDING_CONFIRM', 1),
  (7, 1, 2, 'C', '需要少量帮助', 2, 3, 'PENDING_CONFIRM', 1),
  (8, 1, 2, 'D', '能独立完成', 3, 4, 'PENDING_CONFIRM', 1),
  (9, 2, 3, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (10, 2, 3, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (11, 2, 3, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (12, 2, 3, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (13, 2, 4, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (14, 2, 4, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (15, 2, 4, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (16, 2, 4, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (17, 2, 5, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (18, 2, 5, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (19, 2, 5, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (20, 2, 5, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (21, 2, 6, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (22, 2, 6, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (23, 2, 6, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (24, 2, 6, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (25, 2, 7, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (26, 2, 7, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (27, 2, 7, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (28, 2, 7, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (29, 2, 8, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (30, 2, 8, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (31, 2, 8, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (32, 2, 8, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (33, 2, 9, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (34, 2, 9, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (35, 2, 9, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (36, 2, 9, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (37, 2, 10, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (38, 2, 10, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (39, 2, 10, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (40, 2, 10, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (41, 2, 11, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (42, 2, 11, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (43, 2, 11, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (44, 2, 11, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (45, 2, 12, 'A', '完全不符合', 0, 1, 'PENDING_CONFIRM', 1),
  (46, 2, 12, 'B', '较不符合', 1, 2, 'PENDING_CONFIRM', 1),
  (47, 2, 12, 'C', '较符合', 2, 3, 'PENDING_CONFIRM', 1),
  (48, 2, 12, 'D', '完全符合', 3, 4, 'PENDING_CONFIRM', 1),
  (49, 3, 13, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (50, 3, 13, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (51, 3, 13, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (52, 3, 13, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1),
  (53, 3, 14, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (54, 3, 14, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (55, 3, 14, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (56, 3, 14, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1),
  (57, 3, 15, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (58, 3, 15, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (59, 3, 15, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (60, 3, 15, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1),
  (61, 3, 16, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (62, 3, 16, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (63, 3, 16, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (64, 3, 16, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1),
  (65, 3, 17, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (66, 3, 17, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (67, 3, 17, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (68, 3, 17, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1),
  (69, 3, 18, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (70, 3, 18, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (71, 3, 18, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (72, 3, 18, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1),
  (73, 3, 19, 'A', '没有', 0, 1, 'PENDING_CONFIRM', 1),
  (74, 3, 19, 'B', '偶尔', 1, 2, 'PENDING_CONFIRM', 1),
  (75, 3, 19, 'C', '经常', 2, 3, 'PENDING_CONFIRM', 1),
  (76, 3, 19, 'D', '总是', 3, 4, 'PENDING_CONFIRM', 1);

INSERT INTO scale_score_rule (id, scale_id, rule_scope, compare_op, threshold_min, threshold_max, risk_level, suggest_human, tip_text, priority, config_status, version) VALUES
  (1, 1, 'TOTAL', 'GTE', 5, NULL, 'GOOD', 0, '当前掌握较好，请继续保持。', 10, 'PENDING_CONFIRM', 1),
  (2, 1, 'TOTAL', 'GTE', 2, NULL, 'NORMAL', 0, '建议继续巩固造口护理知识。', 5, 'PENDING_CONFIRM', 1),
  (3, 1, 'TOTAL', 'LT', 2, NULL, 'ATTENTION', 1, '建议联系医护人员进一步指导，或申请人工咨询。', 1, 'PENDING_CONFIRM', 1),
  (4, 2, 'TOTAL', 'GTE', 40, NULL, 'GOOD', 0, '造口适应情况较好，请继续保持。', 10, 'PENDING_CONFIRM', 1),
  (5, 2, 'TOTAL', 'LT', 40, NULL, 'ATTENTION', 1, '建议申请人工咨询，由医护人员进一步评估。', 5, 'PENDING_CONFIRM', 1),
  (6, 3, 'TOTAL', 'GT', 8, NULL, 'HIGH', 1, '建议联系医护人员进行人工咨询。', 10, 'PENDING_CONFIRM', 1),
  (7, 3, 'TOTAL', 'LTE', 8, NULL, 'NORMAL', 0, '当前情绪状态总体平稳，请继续保持。', 5, 'PENDING_CONFIRM', 1);

INSERT INTO followup_template (id, hospital_id, dept_id, template_code, template_name, disease_code, is_default, config_status, version) VALUES
  (1, 1, 1, 'COLORECTAL_STD', '结直肠癌造口术后标准随访模板（课堂示例）', 'colorectal_cancer', 1, 'PENDING_CONFIRM', 1);

INSERT INTO followup_template_item (id, template_id, timepoint_code, timepoint_name, offset_days, scale_id, default_method, adjust_window_days, max_adjust_count, overdue_grace_days, required_flag, sort_order, config_status, version) VALUES
  (1, 1, 'D0', '出院当天', 0, 1, 'ONLINE', 7, 2, 3, 1, 1, 'PENDING_CONFIRM', 1),
  (2, 1, 'D7', '出院后7天', 7, 1, 'PHONE', 7, 2, 3, 1, 2, 'PENDING_CONFIRM', 1),
  (3, 1, 'D30', '出院后30天', 30, 2, 'ONLINE', 7, 2, 3, 1, 3, 'PENDING_CONFIRM', 1),
  (4, 1, 'D90', '出院后90天', 90, 3, 'ONLINE', 7, 2, 3, 1, 4, 'PENDING_CONFIRM', 1),
  (5, 1, 'D180', '出院后180天', 180, 2, 'PHONE', 7, 2, 3, 1, 5, 'PENDING_CONFIRM', 1);

INSERT INTO edu_article (id, dept_id, category_code, title, summary, content_html, publish_status, published_by, published_at) VALUES
  (1, 1, 'care', '造口袋更换与周围皮肤护理', '掌握规范更换造口袋的步骤，保护造口周围皮肤。', '<h3>造口袋更换步骤</h3><ol><li>准备用物并洗净双手。</li><li>轻柔揭除旧造口袋，观察造口及周围皮肤。</li><li>用温水清洁造口周围皮肤并彻底擦干。</li><li>测量造口大小，裁剪底盘开口。</li><li>粘贴新造口袋并轻压固定。</li></ol><p>如出现皮肤破损、渗液或造口颜色异常，请及时联系医护人员。</p>', 'PUBLISHED', 1, '2026-12-25 09:00:00'),
  (2, 1, 'diet', '造口术后饮食注意事项', '循序渐进恢复饮食，注意观察排便性状。', '<h3>饮食指导</h3><p>术后饮食应循序渐进，少量多餐，细嚼慢咽。可记录饮食与排便情况，避免一次进食过多产气食物。如出现腹胀、腹痛、呕吐或排便明显异常，请及时就医。</p>', 'PUBLISHED', 1, '2026-12-25 09:10:00'),
  (3, 1, 'psychology', '与造口和平共处：心理调适小贴士', '接纳情绪变化，逐步重建生活信心。', '<h3>心理调适</h3><p>术后出现担心、焦虑是常见反应。可以通过与家人朋友交流、规律作息、逐步恢复日常活动来调整。如情绪困扰持续存在，可申请人工咨询或寻求专业心理支持。</p>', 'PUBLISHED', 1, '2026-12-25 09:20:00');

INSERT INTO ai_knowledge_doc (id, dept_id, doc_title, category_code, keywords, content, publish_status, config_status, version) VALUES
  (1, 1, '造口周围皮肤红肿破溃的处理', 'care', '造口周围皮肤,红肿,破溃,皮炎,渗液', '造口周围皮肤出现轻度红肿时，应保持局部清洁干燥，检查底盘裁剪是否合适，避免频繁更换造成皮肤损伤。如出现明显破溃、渗液增多、疼痛加重或发热，应及时到医院造口门诊就诊。', 'PUBLISHED', 'CONFIRMED', 1),
  (2, 1, '造口术后饮食与胀气观察', 'diet', '饮食,胀气,腹胀,排便,排气', '术后饮食宜少量多餐、细嚼慢咽，逐步恢复普通饮食。出现轻微胀气时可适当活动并观察排便排气情况；如腹胀持续加重、伴腹痛或停止排气排便，应及时就医。', 'PUBLISHED', 'CONFIRMED', 1),
  (3, 1, '造口袋更换与底盘裁剪要点', 'care', '造口袋,更换,底盘,裁剪,粘贴', '更换造口袋前洗净双手，轻柔揭除旧袋，温水清洁造口周围皮肤并擦干。测量造口大小后裁剪底盘，开口一般较造口边缘稍大；粘贴后轻压底盘使其贴合。若造口颜色变暗或异常，请及时就医。', 'PUBLISHED', 'CONFIRMED', 1);

INSERT INTO ai_prompt_template (id, dept_id, prompt_code, prompt_name, system_prompt, model_provider, temperature, max_tokens, config_status, version) VALUES
  (1, 1, 'STOMA_QA_SYSTEM', '造口随访问答系统提示词', '你是重庆医科大学附属第一医院肠外科造口术后随访系统的健康管理助手。请仅依据提供的院内知识库资料，用通俗、简洁的中文回答患者问题；不得作出诊断结论或调整用药建议；回答末尾提醒患者如有不适及时线下就医。', 'QWEN', 0.3, 600, 'PENDING_CONFIRM', 1),
  (2, 1, 'MOCK_FALLBACK', '降级问答提示词', '当前智能问答处于降级状态，请使用院内知识库摘要给出保守、安全的健康管理提示，不作诊断，并建议患者必要时申请人工咨询或线下就医。', 'OLLAMA', 0.2, 400, 'PENDING_CONFIRM', 1);

INSERT INTO ai_emergency_keyword (id, dept_id, keyword, category_code, match_type, alert_message, auto_create_ticket, enabled, config_status, version) VALUES
  (1, 1, '大出血', 'bleeding', 'CONTAINS', '您描述的情况可能涉及大出血，请立即停止活动并前往医院急诊或拨打120，不要等待在线回复。', 1, 1, 'PENDING_CONFIRM', 1),
  (2, 1, '晕厥', 'syncope', 'CONTAINS', '出现晕厥或意识不清属于紧急情况，请立即呼叫旁人协助并拨打120或前往急诊。', 1, 1, 'PENDING_CONFIRM', 1),
  (3, 1, '剧烈腹痛', 'pain', 'CONTAINS', '剧烈腹痛需要尽快明确原因，请立即前往医院急诊或拨打120。', 1, 1, 'PENDING_CONFIRM', 1),
  (4, 1, '造口脱垂', 'stoma', 'CONTAINS', '造口脱垂可能发生嵌顿，请避免自行还纳，尽快前往医院造口门诊或急诊处理。', 1, 1, 'PENDING_CONFIRM', 1),
  (5, 1, '肠梗阻', 'pain', 'CONTAINS', '疑似肠梗阻请暂时禁食禁水，并立即前往医院急诊就诊。', 1, 1, 'PENDING_CONFIRM', 1);

INSERT INTO work_order_rule (id, dept_id, rule_code, dispatch_mode, response_limit_hours, overdue_highlight, allow_transfer, config_status, version) VALUES
  (1, 1, 'DEFAULT_POOL', 'DEPT_POOL', 24, 1, 1, 'PENDING_CONFIRM', 1);

INSERT INTO work_time_config (id, dept_id, config_type, weekday_mask, work_start_time, work_end_time, remark, config_status, version) VALUES
  (1, 1, 'WEEKDAY', '1,2,3,4,5', '08:30:00', '17:30:00', '工作日 08:30-17:30', 'PENDING_CONFIRM', 1);

INSERT INTO approval_flow (id, dept_id, flow_code, flow_name, enabled, config_status, version) VALUES
  (1, 1, 'PATIENT_CANCEL', '患者注销审批流', 1, 'PENDING_CONFIRM', 1),
  (2, 1, 'PLAN_ADJUST_OVER', '超限计划调整审批流', 1, 'PENDING_CONFIRM', 1);

INSERT INTO approval_node (id, flow_id, node_order, node_code, node_name, approver_role, action_type, config_status, version) VALUES
  (1, 1, 1, 'DEPT_ADMIN_APPROVE', '科室负责人审批', 'DEPT_ADMIN', 'APPROVE', 'PENDING_CONFIRM', 1),
  (2, 2, 1, 'DEPT_ADMIN_APPROVE', '科室负责人审批', 'DEPT_ADMIN', 'APPROVE', 'PENDING_CONFIRM', 1);

INSERT INTO activity (id, dept_id, title, activity_time, location, quota, enrolled_count, intro, status, lock_version) VALUES
  (1, 1, '造口患者健康沙龙（示例活动）', '2027-01-15 09:30:00', '重医附一院门诊大厅健康宣教室', 20, 0, '面向造口术后患者及家属的健康宣教与经验交流活动，现场提供造口护理咨询。', 'PUBLISHED', 0);

INSERT INTO patient_profile (id, user_id, hospital_id, dept_id, owner_staff_id, patient_name, phone_hash, phone_masked, gender, birth_ym, admission_no, disease_code, discharge_date, bind_status, account_status) VALUES
  (1, NULL, 1, 1, 2, '测试患者A', 'f8744b611d2a8b1e55c18cbfc746bcfe00d30d92f552c4ed1f90d5d326293ca8', '138****0001', 'M', '1970-01', 'ZY20260001', 'colorectal_cancer', '2026-12-28', 'UNBOUND', 'ACTIVE');

INSERT INTO med_surgery_record (id, patient_id, dept_id, staff_id, surgery_date, surgery_name, stoma_type_code, stoma_position, disease_code, discharge_date, complication_note, remark, status) VALUES
  (1, 1, 1, 2, '2026-12-20', '结肠癌根治术+乙状结肠造口术', 'colostomy', '左下腹', 'colorectal_cancer', '2026-12-28', '无', '课堂演示用自造数据', 'SUBMITTED');

-- 将自增起点调整到 1000，避免演示数据固定 ID 冲突
ALTER TABLE sys_user ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_role ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_user_role ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_menu ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_role_menu ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_dict_type ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_dict_item ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_oper_log ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE org_hospital ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE org_department ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE org_staff_profile ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE patient_profile ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE patient_bind_code ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE patient_bind_log ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE patient_device_token ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE med_pre_assessment ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE med_surgery_record ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE med_discharge_edu ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_template ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_template_item ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE scale ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE scale_item ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE scale_option ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE scale_score_rule ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_plan ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_plan_adjust_log ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE sys_message ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_record ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_record_answer ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE followup_draft ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE edu_article ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE edu_push_log ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE ai_knowledge_doc ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE ai_prompt_template ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE ai_emergency_keyword ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE ai_qa_record ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE work_order_rule ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE work_time_config ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE consult_ticket ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE activity ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE activity_registration ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE survey_task ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE survey_response ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE rehab_report ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE file_asset ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE approval_flow ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE approval_node ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE approval_instance ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE patient_cancellation_request ALTER COLUMN id RESTART WITH 1000;
