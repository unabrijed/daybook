package proof.connect

// See LOGOS.md for asset sources. Lookup never makes a network request.
internal fun bankLogo(region:String,name:String):Int? = when("$region/$name") {
    "AE/ADCB" -> R.drawable.bank_adcb_com
    "AE/Dubai Islamic Bank" -> R.drawable.bank_dib_ae
    "AE/Emirates NBD" -> R.drawable.bank_emiratesnbd_com
    "AE/First Abu Dhabi Bank" -> R.drawable.bank_bankfab_com
    "AE/Mashreq" -> R.drawable.bank_mashreq_com
    "AR/BBVA" -> R.drawable.bank_bbva_com_ar
    "AR/Banco Galicia" -> R.drawable.bank_galicia_ar
    "AR/Banco Nación" -> R.drawable.bank_bna_com_ar
    "AR/Santander" -> R.drawable.bank_santander_com_ar
    "AT/Bank Austria" -> R.drawable.bank_bankaustria_at
    "AT/Erste Bank" -> R.drawable.bank_erstebank_at
    "AT/Raiffeisen" -> R.drawable.bank_raiffeisen_at
    "AU/ANZ" -> R.drawable.bank_anz_com_au
    "AU/Bendigo Bank" -> R.drawable.bank_bendigobank_com_au
    "AU/Commonwealth Bank" -> R.drawable.bank_commbank_com_au
    "AU/Macquarie Bank" -> R.drawable.bank_macquarie_com_au
    "AU/NAB" -> R.drawable.bank_nab_com_au
    "AU/Westpac" -> R.drawable.bank_westpac_com_au
    "BD/BRAC Bank" -> R.drawable.bank_bracbank_com
    "BD/City Bank" -> R.drawable.bank_citybankplc_com
    "BD/Dutch-Bangla Bank" -> R.drawable.bank_dutchbanglabank_com
    "BD/Sonali Bank" -> R.drawable.bank_sonalibank_com_bd
    "BE/BNP Paribas Fortis" -> R.drawable.bank_bnpparibasfortis_be
    "BE/Belfius" -> R.drawable.bank_belfius_be
    "BE/ING" -> R.drawable.bank_ing_be
    "BE/KBC" -> R.drawable.bank_kbc_be
    "BG/DSK Bank" -> R.drawable.bank_dskbank_bg
    "BG/UBB" -> R.drawable.bank_ubb_bg
    "BG/UniCredit Bulbank" -> R.drawable.bank_unicreditbulbank_bg
    "BH/Bank of Bahrain and Kuwait" -> R.drawable.bank_bbkonline_com
    "BH/National Bank of Bahrain" -> R.drawable.bank_nbbonline_com
    "BR/Banco do Brasil" -> R.drawable.bank_bb_com_br
    "BR/Bradesco" -> R.drawable.bank_bradesco_com_br
    "BR/Caixa" -> R.drawable.bank_caixa_gov_br
    "BR/Itaú" -> R.drawable.bank_itau_com_br
    "BR/Nubank" -> R.drawable.bank_nubank_com_br
    "BT/Bank of Bhutan" -> R.drawable.bank_bob_bt
    "BT/Bhutan National Bank" -> R.drawable.bank_bnb_bt
    "CA/BMO" -> R.drawable.bank_bmo_com
    "CA/CIBC" -> R.drawable.bank_cibc_com
    "CA/Desjardins" -> R.drawable.bank_desjardins_com
    "CA/National Bank" -> R.drawable.bank_nbc_ca
    "CA/RBC Royal Bank" -> R.drawable.bank_rbcroyalbank_com
    "CA/Scotiabank" -> R.drawable.bank_scotiabank_com
    "CA/TD Canada Trust" -> R.drawable.bank_td_com
    "CH/PostFinance" -> R.drawable.bank_postfinance_ch
    "CH/Raiffeisen" -> R.drawable.bank_raiffeisen_ch
    "CH/UBS" -> R.drawable.bank_ubs_com
    "CH/Zürcher Kantonalbank" -> R.drawable.bank_zkb_ch
    "CL/Banco de Chile" -> R.drawable.bank_bancochile_cl
    "CL/BancoEstado" -> R.drawable.bank_bancoestado_cl
    "CL/Santander" -> R.drawable.bank_santander_cl
    "CN/Agricultural Bank of China" -> R.drawable.bank_abchina_com
    "CN/Bank of China" -> R.drawable.bank_boc_cn
    "CN/China Construction Bank" -> R.drawable.bank_ccb_com
    "CN/ICBC" -> R.drawable.bank_icbc_com_cn
    "CO/Banco de Bogotá" -> R.drawable.bank_bancodebogota_com
    "CO/Bancolombia" -> R.drawable.bank_bancolombia_com
    "CO/Davivienda" -> R.drawable.bank_davivienda_com
    "CR/BAC" -> R.drawable.bank_baccredomatic_com
    "CR/Banco Nacional" -> R.drawable.bank_bncr_fi_cr
    "CR/Banco de Costa Rica" -> R.drawable.bank_bancobcr_com
    "CY/Bank of Cyprus" -> R.drawable.bank_bankofcyprus_com
    "CY/Eurobank" -> R.drawable.bank_eurobank_cy
    "CZ/Komerční banka" -> R.drawable.bank_kb_cz
    "CZ/ČSOB" -> R.drawable.bank_csob_cz
    "CZ/Česká spořitelna" -> R.drawable.bank_csas_cz
    "DE/Commerzbank" -> R.drawable.bank_commerzbank_de
    "DE/Deutsche Bank" -> R.drawable.bank_deutsche_bank_de
    "DE/ING" -> R.drawable.bank_ing_de
    "DE/N26" -> R.drawable.bank_n26_com
    "DE/Sparkasse" -> R.drawable.bank_sparkasse_de
    "DE/Volksbank" -> R.drawable.bank_vr_de
    "DK/Danske Bank" -> R.drawable.bank_danskebank_dk
    "DK/Jyske Bank" -> R.drawable.bank_jyskebank_dk
    "DK/Nordea" -> R.drawable.bank_nordea_dk
    "EC/Banco Guayaquil" -> R.drawable.bank_bancoguayaquil_com
    "EC/Banco Pichincha" -> R.drawable.bank_pichincha_com
    "EE/LHV" -> R.drawable.bank_lhv_ee
    "EE/SEB" -> R.drawable.bank_seb_ee
    "EE/Swedbank" -> R.drawable.bank_swedbank_ee
    "EG/Banque Misr" -> R.drawable.bank_banquemisr_com
    "EG/CIB" -> R.drawable.bank_cibeg_com
    "EG/National Bank of Egypt" -> R.drawable.bank_nbe_com_eg
    "ES/BBVA" -> R.drawable.bank_bbva_com_ar
    "ES/Banco Sabadell" -> R.drawable.bank_bancsabadell_com
    "ES/CaixaBank" -> R.drawable.bank_caixabank_es
    "ES/Santander" -> R.drawable.bank_bancosantander_es
    "ET/Awash Bank" -> R.drawable.bank_awashbank_com
    "ET/Commercial Bank of Ethiopia" -> R.drawable.bank_combanketh_et
    "FI/Danske Bank" -> R.drawable.bank_danskebank_dk
    "FI/Nordea" -> R.drawable.bank_nordea_dk
    "FI/OP" -> R.drawable.bank_op_fi
    "FR/BNP Paribas" -> R.drawable.bank_mabanque_bnpparibas
    "FR/Crédit Agricole" -> R.drawable.bank_credit_agricole_fr
    "FR/Crédit Mutuel" -> R.drawable.bank_creditmutuel_fr
    "FR/La Banque Postale" -> R.drawable.bank_labanquepostale_fr
    "FR/Société Générale" -> R.drawable.bank_societegenerale_fr
    "GB/Barclays" -> R.drawable.bank_barclays_co_uk
    "GB/HSBC UK" -> R.drawable.bank_hsbc_co_uk
    "GB/Halifax" -> R.drawable.bank_halifax_co_uk
    "GB/Lloyds Bank" -> R.drawable.bank_lloydsbank_com
    "GB/Monzo" -> R.drawable.bank_monzo_com
    "GB/NatWest" -> R.drawable.bank_natwest_com
    "GB/Nationwide" -> R.drawable.bank_nationwide_co_uk
    "GB/Santander UK" -> R.drawable.bank_santander_co_uk
    "GB/Starling Bank" -> R.drawable.bank_starlingbank_com
    "GH/Absa" -> R.drawable.bank_absa_com_gh
    "GH/Ecobank" -> R.drawable.bank_ecobank_com
    "GR/Alpha Bank" -> R.drawable.bank_alpha_gr
    "GR/Eurobank" -> R.drawable.bank_eurobank_cy
    "GR/National Bank of Greece" -> R.drawable.bank_nbg_gr
    "GR/Piraeus Bank" -> R.drawable.bank_piraeusbank_gr
    "HK/Bank of China (Hong Kong)" -> R.drawable.bank_bochk_com
    "HK/HSBC" -> R.drawable.bank_hsbc_co_uk
    "HK/Hang Seng Bank" -> R.drawable.bank_hangseng_com
    "HK/Standard Chartered" -> R.drawable.bank_sc_com
    "HR/Erste Bank" -> R.drawable.bank_csas_cz
    "HR/PBZ" -> R.drawable.bank_pbz_hr
    "HU/Erste Bank" -> R.drawable.bank_erstebank_hu
    "HU/K&H Bank" -> R.drawable.bank_kh_hu
    "HU/OTP Bank" -> R.drawable.bank_otpbank_hu
    "ID/BNI" -> R.drawable.bank_bni_co_id
    "ID/BRI" -> R.drawable.bank_bri_co_id
    "ID/Bank Central Asia" -> R.drawable.bank_bca_co_id
    "ID/Bank Mandiri" -> R.drawable.bank_bankmandiri_co_id
    "IE/AIB" -> R.drawable.bank_aib_ie
    "IE/Bank of Ireland" -> R.drawable.bank_bankofireland_com
    "IE/PTSB" -> R.drawable.bank_ptsb_ie
    "IE/Revolut" -> R.drawable.bank_revolut_com
    "IL/Bank Hapoalim" -> R.drawable.bank_bankhapoalim_co_il
    "IL/Bank Leumi" -> R.drawable.bank_leumi_co_il
    "IL/Discount Bank" -> R.drawable.bank_discountbank_co_il
    "IN/AU Small Finance Bank" -> R.drawable.bank_aubank_in
    "IN/Axis Bank" -> R.drawable.bank_axisbank_com
    "IN/Bank of Baroda" -> R.drawable.bank_bankofbaroda_in
    "IN/Bank of India" -> R.drawable.bank_bankofindia_co_in
    "IN/Canara Bank" -> R.drawable.bank_canarabank_com
    "IN/Central Bank of India" -> R.drawable.bank_centralbankofindia_co_in
    "IN/Federal Bank" -> R.drawable.bank_federalbank_co_in
    "IN/HDFC Bank" -> R.drawable.bank_hdfcbank_com
    "IN/ICICI Bank" -> R.drawable.bank_icicibank_com
    "IN/IDBI Bank" -> R.drawable.bank_idbibank_in
    "IN/IDFC FIRST Bank" -> R.drawable.bank_idfcfirstbank_com
    "IN/Indian Bank" -> R.drawable.bank_indianbank_in
    "IN/Indian Overseas Bank" -> R.drawable.bank_iob_in
    "IN/IndusInd Bank" -> R.drawable.bank_indusind_com
    "IN/Kotak Mahindra Bank" -> R.drawable.bank_kotak_com
    "IN/Punjab National Bank" -> R.drawable.bank_pnbindia_in
    "IN/RBL Bank" -> R.drawable.bank_rblbank_com
    "IN/South Indian Bank" -> R.drawable.bank_sib_co_in
    "IN/State Bank of India" -> R.drawable.bank_sbi_co_in
    "IN/Union Bank of India" -> R.drawable.bank_unionbankofindia_co_in
    "IN/YES BANK" -> R.drawable.bank_yesbank_in
    "IS/Arion Bank" -> R.drawable.bank_arionbanki_is
    "IS/Landsbankinn" -> R.drawable.bank_landsbankinn_is
    "IS/Íslandsbanki" -> R.drawable.bank_islandsbanki_is
    "IT/BPER Banca" -> R.drawable.bank_bper_it
    "IT/Banco BPM" -> R.drawable.bank_bancobpm_it
    "IT/Intesa Sanpaolo" -> R.drawable.bank_intesasanpaolo_com
    "IT/UniCredit" -> R.drawable.bank_unicredit_it
    "JM/National Commercial Bank" -> R.drawable.bank_jncb_com
    "JM/Scotiabank" -> R.drawable.bank_scotiabank_com
    "JO/Arab Bank" -> R.drawable.bank_arabbank_com
    "JO/Bank of Jordan" -> R.drawable.bank_bankofjordan_com
    "JO/Housing Bank" -> R.drawable.bank_hbtf_com
    "JP/Japan Post Bank" -> R.drawable.bank_jp_bank_japanpost_jp
    "JP/MUFG Bank" -> R.drawable.bank_bk_mufg_jp
    "JP/Mizuho Bank" -> R.drawable.bank_mizuhobank_co_jp
    "JP/SMBC" -> R.drawable.bank_smbc_co_jp
    "KE/Co-operative Bank" -> R.drawable.bank_co_opbank_co_ke
    "KE/Equity Bank" -> R.drawable.bank_equitygroupholdings_com
    "KE/KCB Bank" -> R.drawable.bank_kcbgroup_com
    "KH/ABA Bank" -> R.drawable.bank_ababank_com
    "KH/ACLEDA Bank" -> R.drawable.bank_acledabank_com_kh
    "KR/Hana Bank" -> R.drawable.bank_kebhana_com
    "KR/KB Kookmin Bank" -> R.drawable.bank_kbstar_com
    "KR/Shinhan Bank" -> R.drawable.bank_shinhan_com
    "KR/Woori Bank" -> R.drawable.bank_wooribank_com
    "KW/Gulf Bank" -> R.drawable.bank_gulfbank_com_kw
    "KW/Kuwait Finance House" -> R.drawable.bank_kfh_com
    "KW/National Bank of Kuwait" -> R.drawable.bank_nbk_com
    "KZ/Halyk Bank" -> R.drawable.bank_halykbank_kz
    "KZ/Kaspi Bank" -> R.drawable.bank_kaspi_kz
    "LK/Bank of Ceylon" -> R.drawable.bank_boc_lk
    "LK/Commercial Bank of Ceylon" -> R.drawable.bank_combank_lk
    "LK/Sampath Bank" -> R.drawable.bank_sampath_lk
    "LT/Revolut" -> R.drawable.bank_revolut_com
    "LT/SEB" -> R.drawable.bank_seb_ee
    "LT/Swedbank" -> R.drawable.bank_swedbank_ee
    "LU/BGL BNP Paribas" -> R.drawable.bank_bgl_lu
    "LU/BIL" -> R.drawable.bank_bil_com
    "LU/Spuerkeess" -> R.drawable.bank_spuerkeess_lu
    "LV/Citadele" -> R.drawable.bank_citadele_lv
    "LV/SEB" -> R.drawable.bank_seb_ee
    "LV/Swedbank" -> R.drawable.bank_swedbank_ee
    "MA/Attijariwafa bank" -> R.drawable.bank_attijariwafabank_com
    "MA/Bank of Africa" -> R.drawable.bank_bankofafrica_ma
    "MA/Banque Populaire" -> R.drawable.bank_groupebcp_com
    "MT/Bank of Valletta" -> R.drawable.bank_bov_com
    "MT/HSBC Malta" -> R.drawable.bank_hsbc_co_uk
    "MU/Mauritius Commercial Bank" -> R.drawable.bank_mcb_mu
    "MU/SBM Bank" -> R.drawable.bank_sbmgroup_mu
    "MV/Bank of Maldives" -> R.drawable.bank_bankofmaldives_com_mv
    "MV/Maldives Islamic Bank" -> R.drawable.bank_mib_com_mv
    "MX/BBVA México" -> R.drawable.bank_bbva_com_ar
    "MX/Banamex" -> R.drawable.bank_banamex_com
    "MX/Banorte" -> R.drawable.bank_banorte_com
    "MX/HSBC" -> R.drawable.bank_hsbc_co_uk
    "MX/Santander" -> R.drawable.bank_bancosantander_es
    "MY/CIMB" -> R.drawable.bank_cimb_com_my
    "MY/Maybank" -> R.drawable.bank_maybank2u_com_my
    "MY/Public Bank" -> R.drawable.bank_pbebank_com
    "NG/GTBank" -> R.drawable.bank_gtbank_com
    "NG/UBA" -> R.drawable.bank_ubagroup_com
    "NG/Zenith Bank" -> R.drawable.bank_zenithbank_com
    "NL/ABN AMRO" -> R.drawable.bank_abnamro_nl
    "NL/ING" -> R.drawable.bank_ing_be
    "NL/Rabobank" -> R.drawable.bank_rabobank_nl
    "NL/bunq" -> R.drawable.bank_bunq_com
    "NO/DNB" -> R.drawable.bank_dnb_no
    "NO/Nordea" -> R.drawable.bank_nordea_dk
    "NO/SpareBank 1" -> R.drawable.bank_sparebank1_no
    "NP/Global IME Bank" -> R.drawable.bank_globalimebank_com
    "NP/NIC Asia Bank" -> R.drawable.bank_nicasiabank_com
    "NP/Nabil Bank" -> R.drawable.bank_nabilbank_com
    "NZ/ANZ" -> R.drawable.bank_anz_co_nz
    "NZ/ASB" -> R.drawable.bank_asb_co_nz
    "NZ/BNZ" -> R.drawable.bank_bnz_co_nz
    "NZ/Kiwibank" -> R.drawable.bank_kiwibank_co_nz
    "NZ/Westpac" -> R.drawable.bank_westpac_co_nz
    "OM/National Bank of Oman" -> R.drawable.bank_nbo_om
    "PA/Banco General" -> R.drawable.bank_bgeneral_com
    "PA/Banco Nacional de Panamá" -> R.drawable.bank_banconal_com_pa
    "PE/BBVA" -> R.drawable.bank_bbva_com_ar
    "PE/BCP" -> R.drawable.bank_viabcp_com
    "PE/Interbank" -> R.drawable.bank_interbank_pe
    "PH/BDO Unibank" -> R.drawable.bank_bdo_com_ph
    "PH/BPI" -> R.drawable.bank_bpi_com_ph
    "PH/Metrobank" -> R.drawable.bank_metrobank_com_ph
    "PH/UnionBank" -> R.drawable.bank_unionbankph_com
    "PK/Bank Alfalah" -> R.drawable.bank_bankalfalah_com
    "PK/HBL" -> R.drawable.bank_hbl_com
    "PK/MCB Bank" -> R.drawable.bank_mcb_com_pk
    "PK/Meezan Bank" -> R.drawable.bank_meezanbank_com
    "PK/United Bank" -> R.drawable.bank_ubldigital_com
    "PL/Bank Pekao" -> R.drawable.bank_pekao_com_pl
    "PL/PKO Bank Polski" -> R.drawable.bank_pkobp_pl
    "PL/mBank" -> R.drawable.bank_mbank_pl
    "PT/Caixa Geral de Depósitos" -> R.drawable.bank_cgd_pt
    "PT/Millennium BCP" -> R.drawable.bank_millenniumbcp_pt
    "PT/Novo Banco" -> R.drawable.bank_novobanco_pt
    "PT/Santander" -> R.drawable.bank_santander_pt
    "QA/Commercial Bank" -> R.drawable.bank_cbq_qa
    "QA/Doha Bank" -> R.drawable.bank_dohabank_com
    "QA/QNB" -> R.drawable.bank_qnb_com
    "RO/BCR" -> R.drawable.bank_erstebank_at
    "RO/BRD" -> R.drawable.bank_brd_ro
    "RO/Banca Transilvania" -> R.drawable.bank_bancatransilvania_ro
    "RS/Banca Intesa" -> R.drawable.bank_pbz_hr
    "RS/OTP banka" -> R.drawable.bank_otpbanka_rs
    "RS/Raiffeisen" -> R.drawable.bank_raiffeisenbank_rs
    "RU/Alfa-Bank" -> R.drawable.bank_alfabank_ru
    "RU/Sberbank" -> R.drawable.bank_sberbank_ru
    "RU/VTB" -> R.drawable.bank_vtb_ru
    "SA/Al Rajhi Bank" -> R.drawable.bank_alrajhibank_com_sa
    "SA/Alinma Bank" -> R.drawable.bank_alinma_com
    "SA/Riyad Bank" -> R.drawable.bank_riyadbank_com
    "SA/Saudi National Bank" -> R.drawable.bank_alahli_com
    "SE/Handelsbanken" -> R.drawable.bank_handelsbanken_se
    "SE/Nordea" -> R.drawable.bank_nordea_dk
    "SE/SEB" -> R.drawable.bank_seb_se
    "SE/Swedbank" -> R.drawable.bank_swedbank_se
    "SG/DBS" -> R.drawable.bank_dbs_com_sg
    "SG/OCBC" -> R.drawable.bank_ocbc_com
    "SG/POSB" -> R.drawable.bank_posb_com_sg
    "SG/Standard Chartered" -> R.drawable.bank_sc_com
    "SG/UOB" -> R.drawable.bank_uob_com_sg
    "SI/NLB" -> R.drawable.bank_nlb_si
    "SI/OTP banka" -> R.drawable.bank_otpbanka_si
    "SK/Slovenská sporiteľňa" -> R.drawable.bank_csas_cz
    "SK/Tatra banka" -> R.drawable.bank_tatrabanka_sk
    "SK/VÚB" -> R.drawable.bank_pbz_hr
    "TH/Bangkok Bank" -> R.drawable.bank_bangkokbank_com
    "TH/Kasikornbank" -> R.drawable.bank_kasikornbank_com
    "TH/Krungthai Bank" -> R.drawable.bank_krungthai_com
    "TH/Siam Commercial Bank" -> R.drawable.bank_scb_co_th
    "TR/Akbank" -> R.drawable.bank_akbank_com
    "TR/Garanti BBVA" -> R.drawable.bank_garantibbva_com_tr
    "TR/Ziraat Bankası" -> R.drawable.bank_ziraatbank_com_tr
    "TR/İşbank" -> R.drawable.bank_isbank_com_tr
    "TT/First Citizens" -> R.drawable.bank_firstcitizensgroup_com
    "TT/Republic Bank" -> R.drawable.bank_republictt_com
    "TT/Scotiabank" -> R.drawable.bank_scotiabank_com
    "TW/Bank of Taiwan" -> R.drawable.bank_bot_com_tw
    "TW/CTBC Bank" -> R.drawable.bank_ctbcbank_com
    "TW/Cathay United Bank" -> R.drawable.bank_cathaybk_com_tw
    "TZ/CRDB Bank" -> R.drawable.bank_crdbbank_co_tz
    "TZ/NMB Bank" -> R.drawable.bank_nmbbank_co_tz
    "UA/Oschadbank" -> R.drawable.bank_oschadbank_ua
    "UA/PrivatBank" -> R.drawable.bank_privatbank_ua
    "UA/monobank" -> R.drawable.bank_monobank_ua
    "UG/Centenary Bank" -> R.drawable.bank_centenarybank_co_ug
    "UG/Equity Bank" -> R.drawable.bank_equitygroupholdings_com
    "UG/Stanbic Bank" -> R.drawable.bank_stanbicbank_co_ug
    "US/Bank of America" -> R.drawable.bank_bankofamerica_com
    "US/Capital One" -> R.drawable.bank_capitalone_com
    "US/Chase" -> R.drawable.bank_chase_com
    "US/Citibank" -> R.drawable.bank_citi_com
    "US/PNC Bank" -> R.drawable.bank_pnc_com
    "US/TD Bank" -> R.drawable.bank_td_com
    "US/Truist" -> R.drawable.bank_truist_com
    "US/U.S. Bank" -> R.drawable.bank_usbank_com
    "US/Wells Fargo" -> R.drawable.bank_wellsfargo_com
    "UY/Banco República" -> R.drawable.bank_brou_com_uy
    "UY/Itaú" -> R.drawable.bank_itau_com_uy
    "UY/Santander" -> R.drawable.bank_santander_com_uy
    "VN/BIDV" -> R.drawable.bank_bidv_com_vn
    "VN/Techcombank" -> R.drawable.bank_techcombank_com
    "VN/Vietcombank" -> R.drawable.bank_vietcombank_com_vn
    "VN/VietinBank" -> R.drawable.bank_vietinbank_vn
    "ZA/Absa" -> R.drawable.bank_absa_com_gh
    "ZA/Capitec" -> R.drawable.bank_capitecbank_co_za
    "ZA/First National Bank" -> R.drawable.bank_fnb_co_za
    "ZA/Nedbank" -> R.drawable.bank_nedbank_co_za
    "ZA/Standard Bank" -> R.drawable.bank_stanbicbank_co_ug
    else -> null
}
