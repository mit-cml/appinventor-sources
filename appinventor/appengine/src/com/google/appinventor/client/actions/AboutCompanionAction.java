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
import com.google.gwt.safehtml.shared.SafeHtmlBuilder;
import com.google.gwt.safehtml.shared.SafeHtmlUtils;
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
  private static final String APP_STORE_BADGE_URL =
      "https://appinventor.mit.edu/images/download_on_the_app_store.svg";
  private static final String GOOGLE_PLAY_URL =
      "https://play.google.com/store/apps/details?id=edu.mit.appinventor.aicompanion3"
          + "&pcampaignid=pcampaignidMKT-Other-global-all-co-prtnr-py-PartBadge-Mar2515-1";
  private static final String GOOGLE_PLAY_BADGE_URL =
      "https://appinventor.mit.edu/images/en_badge_web_generic.png";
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
    scrollBody.getElement().getStyle().setProperty("fontSize", "16px");
    scrollBody.getElement().getStyle().setProperty("lineHeight", "1.35");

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
    badgesPanel.add(createBadgeLink(APP_STORE_BADGE_URL,
            MESSAGES.companionAppStoreBadgeAlt(), APP_STORE_URL, "144px"));
    badgesPanel.add(createBadgeLink(GOOGLE_PLAY_BADGE_URL,
            MESSAGES.companionGooglePlayBadgeAlt(), GOOGLE_PLAY_URL, "161px"));
    scrollBody.add(badgesPanel);

    HTML storeNames = createStoreNames();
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

  private HTML createStoreNames() {
    String text = MESSAGES.companionStoreNames();
    String[] brands = {"MIT App Inventor", "MIT AI2 Companion"};
    SafeHtmlBuilder html = new SafeHtmlBuilder();
    int position = 0;
    while (position < text.length()) {
      int nextPosition = -1;
      String nextBrand = null;
      for (String brand : brands) {
        int index = text.indexOf(brand, position);
        if (index >= 0 && (nextPosition < 0 || index < nextPosition)) {
          nextPosition = index;
          nextBrand = brand;
        }
      }
      if (nextPosition < 0) {
        html.append(SafeHtmlUtils.fromString(text.substring(position)));
        break;
      }
      html.append(SafeHtmlUtils.fromString(text.substring(position, nextPosition)));
      html.appendHtmlConstant("<b style=\"color:#222;font-weight:700\">");
      html.append(SafeHtmlUtils.fromString(nextBrand));
      html.appendHtmlConstant("</b>");
      position = nextPosition + nextBrand.length();
    }
    return new HTML(html.toSafeHtml());
  }

  private Anchor createBadgeLink(String imageUrl, String altText, String linkUrl, String width) {
    Anchor anchor = new Anchor();
    anchor.setHref(linkUrl);
    anchor.setTarget("_blank");
    anchor.getElement().setAttribute("rel", "noopener noreferrer");
    Image badge = new Image(imageUrl);
    badge.setHeight("48px");
    badge.setWidth(width);
    badge.setAltText(altText);
    anchor.getElement().appendChild(badge.getElement());
    return anchor;
  }

  private Anchor createQrCodeLink(String text, String qrCodeHtml) {
    Anchor link = new Anchor(text);
    link.setHref("#");
    link.addClickHandler(event -> {
      event.preventDefault();
      showQrCodeDialog(qrCodeHtml);
    });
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
