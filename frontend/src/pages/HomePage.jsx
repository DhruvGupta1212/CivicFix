import { Link } from 'react-router-dom'

const stepIcons = [
  <svg key="issue" viewBox="0 0 32 32" aria-hidden="true">
    <path d="M16 28s10-8.3 10-16a10 10 0 0 0-20 0c0 7.7 10 16 10 16Z" />
    <circle cx="16" cy="12" r="3.5" />
  </svg>,
  <svg key="location" viewBox="0 0 32 32" aria-hidden="true">
    <path d="M4 7.5 12 4l8 3.5L28 4v20.5L20 28l-8-3.5L4 28V7.5Z" />
    <path d="M12 4v20.5m8-17v20.5m-12-11h1m14 7h1" />
  </svg>,
  <svg key="updates" viewBox="0 0 32 32" aria-hidden="true">
    <path d="M6 22.5 12.5 16l4.5 4.5L26 11.5" />
    <path d="M19.5 11.5H26V18M5 5.5v21h22" />
  </svg>,
]

function ArrowIcon() {
  return (
    <svg className="arrow-icon" viewBox="0 0 20 20" fill="none" aria-hidden="true">
      <path d="M3.5 10h12m-5-5 5 5-5 5" />
    </svg>
  )
}

function BrandMark() {
  return (
    <span className="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 32 32" fill="none">
        <path d="M16 3 28 9.5v13L16 29 4 22.5v-13L16 3Z" />
        <path d="m10.5 16.5 3.5 3.5 8-8" />
      </svg>
    </span>
  )
}

function IssueIcon({ type }) {
  if (type === 'road') {
    return (
      <svg viewBox="0 0 28 28" aria-hidden="true">
        <path d="M10 3 6 25m12-22 4 22M14 5v4m0 5v4m0 5v2" />
      </svg>
    )
  }

  if (type === 'waste') {
    return (
      <svg viewBox="0 0 28 28" aria-hidden="true">
        <path d="M5 8h18m-15 0 1 16h10l1-16M11 8V5h6v3m-5 4v8m4-8v8" />
      </svg>
    )
  }

  if (type === 'light') {
    return (
      <svg viewBox="0 0 28 28" aria-hidden="true">
        <path d="M10 21h8m-7 3h6m-3-21a7 7 0 0 0-4 12.7c.8.6 1 1.4 1 2.3h6c0-.9.2-1.7 1-2.3A7 7 0 0 0 14 3Z" />
      </svg>
    )
  }

  return (
    <svg viewBox="0 0 28 28" aria-hidden="true">
      <path d="M14 3s-8 9-8 15a8 8 0 0 0 16 0c0-6-8-15-8-15Z" />
      <path d="M10 19a4 4 0 0 0 4 4" />
    </svg>
  )
}

export default function HomePage({ text }) {
  return (
    <main>
      <section className="hero section-wrap" id="top">
        <div className="hero-copy">
          <h1>
            {text.home.title[0]}
            <br />
            <span>{text.home.title[1]}</span>
          </h1>
          <p className="hero-description">{text.home.description}</p>
          <Link className="button button-primary" to="/signup">
            {text.home.createAccount} <ArrowIcon />
          </Link>
        </div>

        <div className="map-preview" role="img" aria-label={text.home.mapAlt}>
          <span className="map-label map-label-one">{text.home.mapAreas[0]}</span>
          <span className="map-label map-label-two">{text.home.mapAreas[1]}</span>
          <span className="map-label map-label-three">{text.home.mapAreas[2]}</span>
          <svg
            className="map-streets"
            viewBox="0 0 620 440"
            preserveAspectRatio="none"
            aria-hidden="true"
          >
            <path d="M-25 91 649 365M-22 250 648 72M118-25l190 490M398-18 205 466M-20 390 638 141" />
            <path d="M-10 173 641 286M299-18 392 462M18 322 560 11" />
          </svg>
          <span className="map-park park-one" />
          <span className="map-park park-two" />
          <span className="map-pin pin-one" />
          <span className="map-pin pin-two" />
          <span className="map-pin pin-three" />
          <span className="map-preview-tag">{text.home.mapLabel}</span>
        </div>
      </section>

      <section className="steps-section" id="how-it-works">
        <div className="section-wrap">
          <h2>{text.home.stepsTitle}</h2>
          <div className="steps-grid">
            {text.home.steps.map((step, index) => (
              <article className="step-card" key={step.title}>
                <span className="step-icon">{stepIcons[index]}</span>
                <div>
                  <h3>{step.title}</h3>
                  <p>{step.detail}</p>
                </div>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section className="issues-section section-wrap" id="issue-types">
        <h2>{text.home.categoriesTitle}</h2>
        <div className="categories-grid">
          {text.home.categories.map((category) => (
            <div className="category-card" key={category.id}>
              <span className={`category-icon category-icon-${category.icon}`}>
                <IssueIcon type={category.icon} />
              </span>
              <span>{category.label}</span>
            </div>
          ))}
        </div>
      </section>

      <footer className="site-footer">
        <Link className="brand footer-brand" to="/" aria-label="CivicFix home">
          <BrandMark />
          <span>
            Civic<span className="brand-accent">Fix</span>
          </span>
        </Link>
      </footer>
    </main>
  )
}
