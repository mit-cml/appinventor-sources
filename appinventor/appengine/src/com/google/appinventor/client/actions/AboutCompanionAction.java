// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2026 MIT, All Rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.client.widgets.DialogBox;
import com.google.appinventor.components.common.YaVersion;
import com.google.gwt.core.client.GWT;
import com.google.gwt.resources.client.ImageResource;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.Anchor;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.InlineLabel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.SimplePanel;

/**
 * Command for displaying information about the companion app.
 */
public class AboutCompanionAction implements Command {
  private static final String APP_STORE_URL = "https://apple.co/30kwvP2";
  private static final String GOOGLE_PLAY_URL =
      "https://play.google.com/store/apps/details?id=edu.mit.appinventor.aicompanion3"
          + "&pcampaignid=pcampaignidMKT-Other-global-all-co-prtnr-py-PartBadge-Mar2515-1";
  private static final String SIDELOAD_GUIDE_URL =
      "https://www.howtogeek.com/313433/how-to-sideload-apps-on-android/";

  @Override
  public void execute() {
    final DialogBox db = new DialogBox(false, true);
    db.setText(MESSAGES.aboutCompanionDialogTitle());
    db.setStyleName("ode-DialogBox");
    db.setWidth("460px");
    db.getElement().getStyle().setProperty("maxWidth", "calc(100vw - 32px)");
    db.setGlassEnabled(true);
    db.setAnimationEnabled(true);

    FlowPanel dialogBoxContents = new FlowPanel();
    dialogBoxContents.setStyleName("ode-VerticalLayout");

    FlowPanel scrollBody = new FlowPanel();
    scrollBody.getElement().getStyle().setProperty("maxHeight", "60vh");
    scrollBody.getElement().getStyle().setProperty("overflowY", "auto");
    scrollBody.getElement().getStyle().setProperty("textAlign", "center");

    Label versionLabel = new Label(MESSAGES.companionVersions(
            YaVersion.PREFERRED_COMPANION, YaVersion.PREFERRED_COMPANION + "u"));
    versionLabel.getElement().getStyle().setProperty("fontWeight", "bold");
    versionLabel.getElement().getStyle().setProperty("marginBottom", "8px");
    scrollBody.add(versionLabel);

    Label installPrompt = new Label(MESSAGES.companionInstallPrompt());
    installPrompt.getElement().getStyle().setProperty("marginBottom", "10px");
    scrollBody.add(installPrompt);

    FlowPanel badgesPanel = new FlowPanel();
    badgesPanel.getElement().getStyle().setProperty("display", "flex");
    badgesPanel.getElement().getStyle().setProperty("flexWrap", "wrap");
    badgesPanel.getElement().getStyle().setProperty("justifyContent", "center");
    badgesPanel.getElement().getStyle().setProperty("gap", "10px");
    badgesPanel.add(createBadgeLink(Ode.getImageBundle().appStoreBadge(),
            MESSAGES.companionAppStoreBadgeAlt(), APP_STORE_URL));
    badgesPanel.add(createBadgeLink(Ode.getImageBundle().googlePlayBadge(),
            MESSAGES.companionGooglePlayBadgeAlt(), GOOGLE_PLAY_URL));
    scrollBody.add(badgesPanel);

    Label storeNames = new Label(MESSAGES.companionStoreNames());
    storeNames.getElement().getStyle().setProperty("marginTop", "8px");
    storeNames.getElement().getStyle().setProperty("marginBottom", "10px");
    scrollBody.add(storeNames);

    //noinspection ConstantValue
    if (!YaVersion.COMPANION_UPDATE_URL1.isEmpty()) {
      String baseUrl = GWT.getHostPageBaseURL();
      baseUrl = baseUrl.substring(0, baseUrl.length() - 1);  // strip trailing slash
      String url = baseUrl + YaVersion.COMPANION_UPDATE_URL1;

      final String qrCodeHtml = BlocklyPanel.getQRCode(url);
      FlowPanel apkFallbackPanel = new FlowPanel();
      apkFallbackPanel.getElement().getStyle().setProperty("marginTop", "10px");
      apkFallbackPanel.getElement().getStyle().setProperty("marginBottom", "10px");
      apkFallbackPanel.add(new InlineLabel(MESSAGES.companionApkPrefix()));
      apkFallbackPanel.add(createQrCodeLink(MESSAGES.companionApkQrLinkText(), qrCodeHtml));
      apkFallbackPanel.add(new InlineLabel(MESSAGES.companionApkMiddle()));
      apkFallbackPanel.add(createExternalLink(
          MESSAGES.companionSideloadLinkText(), SIDELOAD_GUIDE_URL));
      apkFallbackPanel.add(new InlineLabel(MESSAGES.companionApkSuffix()));
      scrollBody.add(apkFallbackPanel);

      FlowPanel qrCodePanel = new FlowPanel();
      qrCodePanel.add(createQrCodeLink(qrCodeHtml));
      scrollBody.add(qrCodePanel);
    }

    dialogBoxContents.add(scrollBody);

    SimplePanel holder = new SimplePanel();
    Button ok = new Button(MESSAGES.hdrClose());
    ok.addClickHandler((e) -> db.hide());
    holder.add(ok);
    dialogBoxContents.add(holder);

    db.setWidget(dialogBoxContents);
    db.center();
  }

  private Anchor createBadgeLink(ImageResource resource, String altText, String url) {
    Anchor anchor = new Anchor();
    anchor.setHref(url);
    anchor.setTarget("_blank");
    anchor.getElement().setAttribute("rel", "noopener noreferrer");
    Image badge = new Image(resource);
    badge.setHeight("48px");
    badge.setWidth(Math.round(48.0 * resource.getWidth() / resource.getHeight()) + "px");
    badge.setAltText(altText);
    anchor.getElement().appendChild(badge.getElement());
    return anchor;
  }

  private Anchor createQrCodeLink(String text, String qrCodeHtml) {
    Anchor link = new Anchor(text);
    link.addClickHandler(event -> {
      event.preventDefault();
      showQrCodeDialog(qrCodeHtml);
    });
    return link;
  }

  private Anchor createQrCodeLink(String qrCodeHtml) {
    Anchor link = new Anchor();
    link.addClickHandler(event -> {
      event.preventDefault();
      showQrCodeDialog(qrCodeHtml);
    });
    link.getElement().appendChild(new HTML(qrCodeHtml).getElement());
    return link;
  }

  private void showQrCodeDialog(String qrCodeHtml) {
    final DialogBox qrDialog = new DialogBox(false, true);
    qrDialog.setText(MESSAGES.companionApkQrDialogTitle());
    qrDialog.setStyleName("ode-DialogBox");
    qrDialog.setWidth("300px");

    FlowPanel contents = new FlowPanel();
    contents.setStyleName("ode-VerticalLayout");
    contents.getElement().getStyle().setProperty("textAlign", "center");
    HTML qrCode = new HTML(qrCodeHtml);
    qrCode.getElement().getFirstChildElement().getStyle().setProperty("width", "256px");
    qrCode.getElement().getFirstChildElement().getStyle().setProperty("height", "256px");
    qrCode.getElement().getFirstChildElement().setAttribute(
        "alt", MESSAGES.companionApkQrDialogTitle());
    contents.add(qrCode);

    Button close = new Button(MESSAGES.hdrClose());
    close.addClickHandler(event -> qrDialog.hide());
    contents.add(close);
    qrDialog.setWidget(contents);
    qrDialog.center();
  }

  private Anchor createExternalLink(String text, String url) {
    Anchor link = new Anchor(text, url);
    link.setTarget("_blank");
    link.getElement().setAttribute("rel", "noopener noreferrer");
    return link;
  }
}